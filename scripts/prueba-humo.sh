#!/usr/bin/env bash
# Prueba de humo de extremo a extremo sobre los contenedores de docker-compose.
# Recorre el flujo del cliente y del administrador contra la API real (backend + PostgreSQL).
# Uso: ADMIN_USER=... ADMIN_PASS=... ./scripts/prueba-humo.sh [http://localhost:8080/api]
set -uo pipefail

BASE="${1:-http://localhost:8080/api}"
ADMIN_USER="${ADMIN_USER:?Define ADMIN_USER}"
ADMIN_PASS="${ADMIN_PASS:?Define ADMIN_PASS}"
CLIENTE="cliente.demo$(date +%s)@pixelvault.pe"
CLAVE="Demo12345"
FALLOS=0
PASO=0

paso() {  # paso "descripcion" codigo_esperado codigo_obtenido [detalle]
  PASO=$((PASO + 1))
  if [ "$2" = "$3" ]; then
    printf '  [OK]    %02d. %-58s HTTP %s %s\n' "$PASO" "$1" "$3" "${4:-}"
  else
    printf '  [FALLO] %02d. %-58s esperado %s, obtenido %s %s\n' "$PASO" "$1" "$2" "$3" "${4:-}"
    FALLOS=$((FALLOS + 1))
  fi
}

# llamar METODO RUTA [TOKEN] [JSON] -> deja el cuerpo en $CUERPO y el codigo en $CODIGO
llamar() {
  local args=(-s -o /tmp/respuesta.json -w '%{http_code}' -X "$1" "$BASE$2" -H 'Content-Type: application/json')
  [ -n "${3:-}" ] && args+=(-H "Authorization: Bearer $3")
  [ -n "${4:-}" ] && args+=(-d "$4")
  CODIGO=$(curl "${args[@]}")
  CUERPO=$(cat /tmp/respuesta.json)
}

echo "== Esperando al backend en $BASE =="
for i in $(seq 1 60); do
  curl -sf "$BASE/juegos" > /dev/null && break
  sleep 3
done

echo
echo "== Flujo del cliente (RF-01 a RF-08) =="
llamar GET /juegos
paso "Catalogo publico (GET /api/juegos)" 200 "$CODIGO" "· $(jq length <<<"$CUERPO") juegos"
ELDEN=$(jq '.[] | select(.nombre=="Elden Ring") | .id' <<<"$CUERPO")
GTA=$(jq '.[] | select(.nombre=="GTA V Online") | .id' <<<"$CUERPO")

llamar POST /registro "" "{\"username\":\"$CLIENTE\",\"password\":\"$CLAVE\"}"
paso "Registro de cliente con BCrypt (POST /api/registro)" 200 "$CODIGO"

llamar POST /login "" "{\"username\":\"$CLIENTE\",\"password\":\"$CLAVE\"}"
TOKEN=$(jq -r .token <<<"$CUERPO")
paso "Login con JWT (POST /api/login)" 200 "$CODIGO"

llamar POST /cupones/validar "" '{"codigo":"PIXEL10"}'
paso "Cupon PIXEL10 valido (POST /api/cupones/validar)" 200 "$CODIGO" "· $(jq -r .porcentaje <<<"$CUERPO") %"

llamar POST /compras "" "{\"items\":[{\"juegoId\":$ELDEN,\"cantidad\":1}]}"
paso "Compra sin token rechazada" 401 "$CODIGO"

llamar POST /compras "$TOKEN" "{\"items\":[{\"juegoId\":$ELDEN,\"cantidad\":2}],\"cuponCodigo\":\"PIXEL10\"}"
COMPRA=$(jq .id <<<"$CUERPO")
paso "Compra de 2 x Elden Ring con PIXEL10 (POST /api/compras)" 200 "$CODIGO" "· total S/ $(jq -r .total <<<"$CUERPO")"

llamar POST /compras "$TOKEN" "{\"items\":[{\"juegoId\":$ELDEN,\"cantidad\":999}]}"
paso "Compra sin stock suficiente rechazada" 400 "$CODIGO" "· $(jq -r .error <<<"$CUERPO")"

llamar GET /juegos/"$ELDEN"
paso "Stock descontado (GET /api/juegos/{id})" 200 "$CODIGO" "· stock $(jq .stock <<<"$CUERPO") (era 10)"

llamar GET /compras/historial "$TOKEN"
paso "Historial del cliente (GET /api/compras/historial)" 200 "$CODIGO" "· $(jq length <<<"$CUERPO") compra(s)"

llamar POST /devoluciones "$TOKEN" "{\"compraId\":$COMPRA,\"motivo\":\"La clave no se activa\"}"
DEVOLUCION=$(jq .id <<<"$CUERPO")
paso "Solicitud de devolucion (POST /api/devoluciones)" 201 "$CODIGO" "· estado $(jq -r .estado <<<"$CUERPO")"

llamar POST /devoluciones "$TOKEN" "{\"compraId\":$COMPRA,\"motivo\":\"Otra vez\"}"
paso "Devolucion duplicada rechazada" 400 "$CODIGO"

echo
echo "== Autorizacion con Spring Security =="
llamar GET /admin/reportes/inventario
paso "Reporte sin token" 401 "$CODIGO"
llamar GET /admin/reportes/inventario "$TOKEN"
paso "Reporte con rol CLIENTE" 403 "$CODIGO"

echo
echo "== Flujo del administrador (CU-08 y RF-09) =="
llamar POST /login "" "{\"username\":\"$ADMIN_USER\",\"password\":\"$ADMIN_PASS\"}"
ADMIN=$(jq -r .token <<<"$CUERPO")
paso "Login del administrador" 200 "$CODIGO"

llamar GET "/admin/devoluciones?estado=PENDIENTE" "$ADMIN"
paso "Devoluciones pendientes (GET /api/admin/devoluciones)" 200 "$CODIGO" "· $(jq length <<<"$CUERPO") pendiente(s)"

llamar PUT /admin/devoluciones/"$DEVOLUCION" "$ADMIN" '{"estado":"APROBADA","observacion":"Clave verificada"}'
paso "Aprobar devolucion (PUT /api/admin/devoluciones/{id})" 200 "$CODIGO" "· estado $(jq -r .estado <<<"$CUERPO")"

llamar GET /juegos/"$ELDEN"
paso "Stock repuesto tras la devolucion" 200 "$CODIGO" "· stock $(jq .stock <<<"$CUERPO")"

llamar POST /compras "$TOKEN" "{\"items\":[{\"juegoId\":$GTA,\"cantidad\":1}]}"
paso "Nueva compra de GTA V Online" 200 "$CODIGO" "· total S/ $(jq -r .total <<<"$CUERPO")"

llamar GET /admin/reportes/ventas "$ADMIN"
paso "Reporte de ventas R2 (GET /api/admin/reportes/ventas)" 200 "$CODIGO"
jq -c '{totalVentas, pedidos, ticketPromedio, cuponesUsados, ventasPorPlataforma}' <<<"$CUERPO" | sed 's/^/          /'

llamar GET /admin/reportes/inventario "$ADMIN"
paso "Reporte de inventario R3 (GET /api/admin/reportes/inventario)" 200 "$CODIGO"
jq -c '{totalJuegos, agotados, pocasUnidades, disponibles}' <<<"$CUERPO" | sed 's/^/          /'

echo
echo "== Resultado: $((PASO - FALLOS)) de $PASO pasos correctos =="
[ "$FALLOS" -eq 0 ]

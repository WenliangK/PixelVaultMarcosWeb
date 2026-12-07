# PixelVault — Prototipo funcional (Alternativa 1: Arquitectura Web Desacoplada)

Este paquete contiene el código fuente para la demo en vivo del APF1:

```
PixelVault-Demo/
├── backend/     -> API REST en Java 17 + Spring Boot + PostgreSQL (JWT)
└── frontend/    -> index.html + styles.css + script.js (HTML5/CSS3/JS)
```

Arquitectura: **Frontend (HTML/CSS/JS)** ⇄ REST API ⇄ **Backend Java/Spring Boot** ⇄ **PostgreSQL**.
Corresponde a la Alternativa 1 seleccionada en el informe APF1.

---

## 0. Arranque rápido con Docker (base + backend + frontend)

```bash
cp .env.example .env      # en Windows: copy .env.example .env  (y edita las claves)
docker-compose up --build -d
```

- Frontend: http://localhost (Nginx) · API: http://localhost:8080/api/juegos
- La base espera a estar `healthy` (pg_isready) antes de arrancar el backend.
- Sin archivo `.env` se usan los valores por defecto (`admin` y el secreto JWT de desarrollo).

## Pruebas e integración continua

```bash
cd backend
mvn test        # 18 pruebas JUnit 5 + Mockito (compras, cupones, usuarios y validación de DTO)
```

`.github/workflows/ci.yml` (GitHub Actions) ejecuta `mvn verify` en cada push y Pull Request a `main`,
y construye la imagen Docker del backend; solo desde `main` la publica en GitHub Container Registry.

### Prueba de humo de extremo a extremo

El job «Prueba de humo con Docker Compose» del CI levanta base, backend y frontend con
`docker compose up --build -d`, muestra `docker ps` y ejecuta `scripts/prueba-humo.sh`, que
recorre el flujo completo contra la API real: registro, login, cupón, compra, control de stock,
historial, devolución, 401/403 de Spring Security, aprobación del administrador y reportes.
Para correrla en tu equipo, con los contenedores arriba:

```bash
ADMIN_USER=admin@pixelvault.pe ADMIN_PASS=<clave de tu .env> ./scripts/prueba-humo.sh
```

## 1. Requisitos previos

- **Java 17** o superior (`java -version`)
- **Maven 3.8+** (`mvn -version`)
- **PostgreSQL** instalado y corriendo (local o en la nube)
- Un navegador para abrir el frontend

## 2. Preparar la base de datos

Crea la base de datos vacía (las tablas las genera Spring Boot / Hibernate automáticamente
gracias a `spring.jpa.hibernate.ddl-auto=update`):

```sql
CREATE DATABASE pixelvault_db;
```

Edita `backend/src/main/resources/application.properties` si tu usuario/clave/host de
PostgreSQL son distintos a los valores por defecto (`postgres` / `admin` / `localhost:5432`, BD `pixelvault_db`).

> Alternativa sin instalar PostgreSQL: `docker-compose up -d db` levanta solo la base de datos con esos mismos valores.

## 3. Levantar el backend (Java / Spring Boot)

```bash
cd backend
mvn spring-boot:run
```

Al iniciar veras en consola: `PixelVault backend corriendo en http://localhost:8080/api`.
En el primer arranque, Hibernate crea las tablas (`usuarios`, `juegos`, `cupones`, `compras`,
`detalle_compra`) y `data.sql` inserta automáticamente:
- 10 videojuegos del catálogo (los mismos que ya tenías en tu `script.js` original)
- 3 cupones: `PIXEL10` (10%), `GAMER20` (20%), `VAULT15` (15%)

### Probar rápidamente que el backend responde
```bash
curl http://localhost:8080/api/juegos
```
Debe devolver el listado de juegos en JSON.

## 4. Abrir el frontend

Sírvelo con un servidor estático (o usa Docker, que lo publica en http://localhost).
Por seguridad, la API solo acepta peticiones de los orígenes configurados en
`PIXELVAULT_CORS_ORIGINS` (por defecto `http://localhost`, el puerto 3000 de `npx serve`
y el 5500 de Live Server). Si abres `index.html` con doble clic (`file://`), el navegador
no envía un origen permitido y la página funciona con el catálogo local de respaldo.

```bash
cd Frontend
npx serve .
```

El `script.js` ya apunta a `http://localhost:8080/api` (el backend Java). Al cargar la
página, sincroniza el catálogo real desde PostgreSQL automáticamente.

> **Importante para la demo:** si por algún motivo el backend no llega a responder en vivo
> (problemas de red, PostgreSQL no disponible, etc.), el frontend cae automáticamente al
> catálogo local de respaldo y sigue funcionando — así la presentación nunca se detiene.
> Verás un aviso en la consola del navegador (F12) indicando cuál fuente de datos se usó.

## 5. Flujo sugerido para la sustentación (5 pantallas)

1. **Portada / Hero** — pantalla de inicio con métricas (`#inicio`).
2. **Catálogo filtrable** — sección `#catalogo`, filtra por plataforma (PC, PlayStation,
   Xbox, Nintendo) y busca por nombre. Los datos vienen de `GET /api/juegos` (Java + PostgreSQL).
3. **Modal de detalles** — clic en una tarjeta de juego abre el modal con género,
   desarrollador, precio y descripción.
4. **Modal de carrito y cupones** — agrega productos, aplica un cupón (`PIXEL10`,
   `GAMER20` o `VAULT15`) validado contra `POST /api/cupones/validar`, y finaliza la compra
   (`POST /api/compras`, requiere haber iniciado sesión).
5. **Modal de autenticación y perfil** — registro (`POST /api/registro`) e inicio de sesión
   (`POST /api/login`) con JWT; el perfil muestra las compras y devoluciones guardadas en
   PostgreSQL y permite solicitar una devolución.

## 6. Endpoints principales (para mostrar en la sustentación)

| Método | Endpoint                  | Descripción                                   | Auth |
|--------|----------------------------|------------------------------------------------|------|
| POST   | `/api/registro`            | RF-01: crea un usuario (password con BCrypt)    | No   |
| POST   | `/api/login`                | RF-01: valida credenciales, devuelve JWT        | No   |
| GET    | `/api/juegos?plataforma=pc` | RF-02: catálogo con filtro dinámico             | No   |
| GET    | `/api/juegos/{id}`          | RF-03: detalle de un juego                      | No   |
| POST   | `/api/cupones/validar`      | RF-05: valida un código de cupón                | No   |
| POST   | `/api/compras`              | RF-04: crea Compra + DetalleCompra              | Sí (Bearer token) |
| GET    | `/api/compras/historial`    | RF-07: historial del usuario autenticado        | Sí (Bearer token) |
| POST   | `/api/devoluciones`         | RF-08: solicita la devolución de una compra     | Sí (Bearer token) |
| GET    | `/api/devoluciones`         | RF-08: devoluciones del usuario autenticado     | Sí (Bearer token) |
| GET    | `/api/admin/devoluciones?estado=PENDIENTE` | CU-08: solicitudes por estado     | Rol ADMIN |
| PUT    | `/api/admin/devoluciones/{id}` | CU-08: aprueba o rechaza (`{"estado":"APROBADA"}`) | Rol ADMIN |
| GET    | `/api/admin/reportes/ventas?desde=&hasta=` | RF-09 / R2: ventas, ticket promedio, por plataforma y por día | Rol ADMIN |
| GET    | `/api/admin/reportes/inventario` | RF-09 / R3: stock con estado Agotado, Pocas unidades o Disponible | Rol ADMIN |

### Seguridad con Spring Security

- Autenticación sin sesión con JWT (2 h); el token incluye el rol del usuario.
- Autorización por rutas en `SecurityConfig`: público (registro, login, catálogo, cupones),
  usuario autenticado (compras y devoluciones) y rol `ADMIN` (`/api/admin/**`).
- Sin token o con token vencido: `401`. Con un rol sin permiso: `403`. Ambos con `{"error": "..."}`.
- La cuenta de administrador se crea al arrancar si existen `PIXELVAULT_ADMIN_USERNAME` y
  `PIXELVAULT_ADMIN_PASSWORD` en el `.env` (ver `.env.example`).

Ejemplo con el administrador:

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/api/login -H "Content-Type: application/json" \
  -d '{"username":"admin@pixelvault.pe","password":"<tu clave de .env>"}' | sed 's/.*"token":"\([^"]*\)".*/\1/')
curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/admin/reportes/inventario
```

## 7. Estructura del backend (arquitectura por capas, ver Diagrama de Clases)

```
com.pixelvault
├── controller/   UsuarioController, JuegoController, CuponController, CompraController, DevolucionController, AdminController
├── service/      interfaces (UsuarioService, JuegoService, CompraService, DevolucionService, ReporteService)
├── service/impl/ implementaciones (UsuarioServiceImpl, JuegoServiceImpl, CompraServiceImpl, DevolucionServiceImpl, ReporteServiceImpl)
├── repository/   UsuarioRepository, JuegoRepository, CuponRepository, CompraRepository, DevolucionRepository
├── model/        Usuario, Juego, Cupon, Compra, DetalleCompra, Devolucion  (entidades JPA -> Diagrama ER)
├── dto/          AuthRequest, CompraRequest, CuponRequest, DevolucionRequest, ResolverDevolucionRequest,
│                 CompraResumen, DevolucionResponse, ReporteVentas, ReporteInventario
├── security/     JwtUtil, JwtAuthFilter
└── config/       SecurityConfig (Spring Security + CORS), AdminInitializer, GlobalExceptionHandler
```

## 8. Notas técnicas

- `spring.jpa.hibernate.ddl-auto=update` crea/actualiza las tablas automáticamente a partir
  de las entidades — cómodo para el avance del curso. Para producción se recomendaría usar
  migraciones (Flyway/Liquibase) en vez de `update`.
- `data.sql` se ejecuta en **cada arranque** y reinicia todo el contenido transaccional
  (borra `detalle_compra`, `compras`, `juegos` y `cupones`, y vuelve a insertar el catálogo
  base). Esto es intencional para que cada ensayo de la sustentación arranque con datos
  limpios; si prefieres conservar las compras entre reinicios, comenta las líneas `DELETE`
  en `data.sql` o cambia `spring.sql.init.mode=always` a `never` después del primer arranque.
- El JWT expira en 2 horas (`pixelvault.jwt.expiration-ms=7200000`), igual que en el
  servidor Node.js original que ya tenías.

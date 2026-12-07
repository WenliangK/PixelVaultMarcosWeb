package com.servidor.service;

import com.servidor.dto.ReporteInventario;
import com.servidor.dto.ReporteVentas;
import com.servidor.model.Compra;
import com.servidor.model.Cupon;
import com.servidor.model.DetalleCompra;
import com.servidor.model.Juego;
import com.servidor.repository.CompraRepository;
import com.servidor.repository.JuegoRepository;
import com.servidor.service.impl.ReporteServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

/** Pruebas de los reportes de administracion R2 y R3 (RF-09). */
@ExtendWith(MockitoExtension.class)
class ReporteServiceImplTest {

    @Mock private CompraRepository compraRepository;
    @Mock private JuegoRepository juegoRepository;

    private ReporteServiceImpl service;

    @BeforeEach
    void preparar() {
        service = new ReporteServiceImpl(compraRepository, juegoRepository);
    }

    private Juego juego(long id, String nombre, String grupo, String precio, int stock) {
        Juego j = new Juego();
        j.setId(id);
        j.setNombre(nombre);
        j.setPlataformaGrupo(grupo);
        j.setPrecio(new BigDecimal(precio));
        j.setStock(stock);
        return j;
    }

    private Compra compra(String estado, String total, String descuento, Cupon cupon, DetalleCompraData... items) {
        Compra c = new Compra();
        c.setEstado(estado);
        c.setFechaCompra(LocalDateTime.of(2026, 12, 5, 10, 0));
        c.setTotal(new BigDecimal(total));
        c.setDescuentoAplicado(new BigDecimal(descuento));
        c.setCupon(cupon);
        for (DetalleCompraData i : items) {
            c.getDetalles().add(new DetalleCompra(c, i.juego(), i.cantidad(), i.juego().getPrecio()));
        }
        return c;
    }

    private record DetalleCompraData(Juego juego, int cantidad) {}

    @Test
    void ventas_sumaSoloComprasCompletadas() {
        Juego pc = juego(1, "CS2", "pc", "100.00", 30);
        Juego ps = juego(2, "Elden Ring", "playstation", "200.00", 10);
        Compra c1 = compra("COMPLETADA", "180.00", "20.00", new Cupon("PIXEL10", new BigDecimal("10")),
                new DetalleCompraData(pc, 2));
        Compra c2 = compra("COMPLETADA", "200.00", "0.00", null, new DetalleCompraData(ps, 1));
        Compra devuelta = compra("DEVUELTA", "999.00", "0.00", null, new DetalleCompraData(ps, 5));
        when(compraRepository.findAllConDetalles()).thenReturn(List.of(c1, c2, devuelta));

        ReporteVentas r = service.ventas(null, null);

        assertEquals(new BigDecimal("380.00"), r.totalVentas());
        assertEquals(2, r.pedidos());
        assertEquals(new BigDecimal("190.00"), r.ticketPromedio());
        assertEquals(1, r.cuponesUsados());
        assertEquals(new BigDecimal("20.00"), r.descuentosOtorgados());
        assertEquals(new BigDecimal("200.00"), r.ventasPorPlataforma().get("pc"));
        assertEquals(new BigDecimal("200.00"), r.ventasPorPlataforma().get("playstation"));
        assertEquals(new BigDecimal("380.00"), r.ventasPorDia().get(LocalDate.of(2026, 12, 5)));
    }

    @Test
    void ventas_fechasInvertidas_lanzaNegocioException() {
        assertThrows(NegocioException.class,
                () -> service.ventas(LocalDate.of(2026, 12, 31), LocalDate.of(2026, 12, 1)));
    }

    @Test
    void inventario_clasificaPorStock() {
        when(juegoRepository.findAll()).thenReturn(List.of(
                juego(1, "Zelda", "nintendo", "280.00", 0),
                juego(2, "Mario Party", "nintendo", "150.00", 8),
                juego(3, "GTA V", "pc", "160.00", 60)));

        ReporteInventario r = service.inventario();

        assertEquals(3, r.totalJuegos());
        assertEquals(1, r.agotados());
        assertEquals(1, r.pocasUnidades());
        assertEquals(1, r.disponibles());
        assertEquals("AGOTADO", r.juegos().get(0).estado());
        assertEquals("DISPONIBLE", r.juegos().get(2).estado());
    }
}

package com.servidor.service;

import com.servidor.dto.DevolucionRequest;
import com.servidor.dto.DevolucionResponse;
import com.servidor.dto.ResolverDevolucionRequest;
import com.servidor.model.Compra;
import com.servidor.model.DetalleCompra;
import com.servidor.model.Devolucion;
import com.servidor.model.Juego;
import com.servidor.model.Usuario;
import com.servidor.repository.CompraRepository;
import com.servidor.repository.DevolucionRepository;
import com.servidor.service.impl.DevolucionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/** Pruebas de las reglas de devolucion (RF-08, CU-06 y CU-08). */
@ExtendWith(MockitoExtension.class)
class DevolucionServiceImplTest {

    @Mock private DevolucionRepository devolucionRepository;
    @Mock private CompraRepository compraRepository;

    private DevolucionServiceImpl service;
    private Compra compra;
    private Juego juego;

    @BeforeEach
    void preparar() {
        service = new DevolucionServiceImpl(devolucionRepository, compraRepository);
        Usuario usuario = new Usuario("ana@correo.com", "hash");
        usuario.setId(1L);
        juego = new Juego();
        juego.setId(9L);
        juego.setNombre("FIFA 24");
        juego.setPrecio(new BigDecimal("220.00"));
        juego.setStock(5);
        compra = new Compra();
        compra.setId(30L);
        compra.setUsuario(usuario);
        compra.setTotal(new BigDecimal("440.00"));
        compra.getDetalles().add(new DetalleCompra(compra, juego, 2, juego.getPrecio()));
    }

    private DevolucionRequest solicitud(long compraId) {
        DevolucionRequest req = new DevolucionRequest();
        req.setCompraId(compraId);
        req.setMotivo("  La clave no funciona  ");
        return req;
    }

    private ResolverDevolucionRequest resolucion(String estado) {
        ResolverDevolucionRequest req = new ResolverDevolucionRequest();
        req.setEstado(estado);
        req.setObservacion("Revisado por Operaciones");
        return req;
    }

    @Test
    void solicitar_compraPropiaEnPlazo_quedaPendiente() {
        when(compraRepository.findById(30L)).thenReturn(Optional.of(compra));
        when(devolucionRepository.existsByCompraIdAndEstadoIn(eq(30L), anyCollection())).thenReturn(false);
        when(devolucionRepository.save(any(Devolucion.class))).thenAnswer(inv -> inv.getArgument(0));

        DevolucionResponse r = service.solicitar(1L, solicitud(30L));

        assertEquals("PENDIENTE", r.estado());
        assertEquals("La clave no funciona", r.motivo());
        assertEquals(30L, r.compraId());
    }

    @Test
    void solicitar_compraDeOtroUsuario_lanzaNegocioException() {
        when(compraRepository.findById(30L)).thenReturn(Optional.of(compra));
        assertThrows(NegocioException.class, () -> service.solicitar(2L, solicitud(30L)));
    }

    @Test
    void solicitar_fueraDePlazo_lanzaNegocioException() {
        compra.setFechaCompra(LocalDateTime.now().minusDays(DevolucionServiceImpl.PLAZO_DIAS + 1L));
        when(compraRepository.findById(30L)).thenReturn(Optional.of(compra));
        assertThrows(NegocioException.class, () -> service.solicitar(1L, solicitud(30L)));
    }

    @Test
    void solicitar_conSolicitudPrevia_lanzaNegocioException() {
        when(compraRepository.findById(30L)).thenReturn(Optional.of(compra));
        when(devolucionRepository.existsByCompraIdAndEstadoIn(eq(30L), anyCollection())).thenReturn(true);
        assertThrows(NegocioException.class, () -> service.solicitar(1L, solicitud(30L)));
    }

    @Test
    void resolver_aprobada_marcaCompraDevueltaYReponeStock() {
        Devolucion d = new Devolucion(compra, "La clave no funciona");
        d.setId(4L);
        when(devolucionRepository.findById(4L)).thenReturn(Optional.of(d));

        DevolucionResponse r = service.resolver(4L, resolucion("APROBADA"));

        assertEquals("APROBADA", r.estado());
        assertEquals("DEVUELTA", compra.getEstado());
        assertEquals(7, juego.getStock());
    }

    @Test
    void resolver_rechazada_noCambiaCompraNiStock() {
        Devolucion d = new Devolucion(compra, "Ya no lo quiero");
        d.setId(5L);
        when(devolucionRepository.findById(5L)).thenReturn(Optional.of(d));

        service.resolver(5L, resolucion("RECHAZADA"));

        assertEquals("COMPLETADA", compra.getEstado());
        assertEquals(5, juego.getStock());
    }

    @Test
    void resolver_solicitudYaResuelta_lanzaNegocioException() {
        Devolucion d = new Devolucion(compra, "Duplicada");
        d.setEstado("RECHAZADA");
        when(devolucionRepository.findById(6L)).thenReturn(Optional.of(d));
        assertThrows(NegocioException.class, () -> service.resolver(6L, resolucion("APROBADA")));
    }
}

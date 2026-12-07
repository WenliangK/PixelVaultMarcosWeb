package com.servidor.service;

import com.servidor.dto.CompraRequest;
import com.servidor.model.Compra;
import com.servidor.model.Juego;
import com.servidor.model.Usuario;
import com.servidor.repository.CompraRepository;
import com.servidor.repository.CuponRepository;
import com.servidor.repository.JuegoRepository;
import com.servidor.repository.UsuarioRepository;
import com.servidor.service.impl.CompraServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Pruebas del control de stock en la compra (INC-07, RNF-02). */
@ExtendWith(MockitoExtension.class)
class CompraStockTest {

    @Mock private CompraRepository compraRepository;
    @Mock private JuegoRepository juegoRepository;
    @Mock private CuponRepository cuponRepository;
    @Mock private UsuarioRepository usuarioRepository;

    private CompraServiceImpl service;
    private Juego juego;

    @BeforeEach
    void preparar() {
        service = new CompraServiceImpl(compraRepository, juegoRepository, cuponRepository, usuarioRepository);
        Usuario usuario = new Usuario("ana@correo.com", "hash");
        usuario.setId(1L);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        juego = new Juego();
        juego.setId(5L);
        juego.setNombre("Elden Ring");
        juego.setPrecio(new BigDecimal("250.00"));
        juego.setStock(3);
        when(juegoRepository.findById(5L)).thenReturn(Optional.of(juego));
    }

    private CompraRequest pedido(int cantidad) {
        CompraRequest.ItemCompraRequest item = new CompraRequest.ItemCompraRequest();
        item.setJuegoId(5L);
        item.setCantidad(cantidad);
        CompraRequest req = new CompraRequest();
        req.setItems(List.of(item));
        return req;
    }

    @Test
    void crearCompra_descuentaElStockVendido() {
        when(compraRepository.save(any(Compra.class))).thenAnswer(inv -> inv.getArgument(0));
        service.crearCompra(1L, pedido(2));
        assertEquals(1, juego.getStock());
    }

    @Test
    void crearCompra_sinStockSuficiente_lanzaNegocioExceptionYNoGuarda() {
        NegocioException ex = assertThrows(NegocioException.class, () -> service.crearCompra(1L, pedido(4)));
        assertTrue(ex.getMessage().contains("Stock insuficiente"));
        assertEquals(3, juego.getStock());
        verify(compraRepository, never()).save(any());
    }
}

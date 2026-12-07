package com.servidor.dto;

import com.servidor.model.Compra;
import com.servidor.model.DetalleCompra;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Vista de una compra para el historial del cliente (RF-07, reporte R1). */
public record CompraResumen(
        Long id,
        LocalDateTime fechaCompra,
        String estado,
        String cuponCodigo,
        BigDecimal subtotal,
        BigDecimal descuentoAplicado,
        BigDecimal total,
        List<Item> items) {

    public record Item(Long juegoId, String juego, String plataforma, Integer cantidad, BigDecimal precioUnitario) {
        static Item desde(DetalleCompra d) {
            return new Item(d.getJuego().getId(), d.getJuego().getNombre(), d.getJuego().getPlataforma(),
                    d.getCantidad(), d.getPrecioUnitario());
        }
    }

    public static CompraResumen desde(Compra c) {
        return new CompraResumen(
                c.getId(),
                c.getFechaCompra(),
                c.getEstado(),
                c.getCupon() == null ? null : c.getCupon().getCodigo(),
                c.getSubtotal(),
                c.getDescuentoAplicado(),
                c.getTotal(),
                c.getDetalles().stream().map(Item::desde).toList());
    }
}

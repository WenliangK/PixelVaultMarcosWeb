package com.servidor.dto;

import com.servidor.model.Devolucion;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record DevolucionResponse(
        Long id,
        Long compraId,
        String cliente,
        BigDecimal totalCompra,
        String motivo,
        String estado,
        LocalDateTime fechaSolicitud,
        LocalDateTime fechaResolucion,
        String observacion) {

    public static DevolucionResponse desde(Devolucion d) {
        return new DevolucionResponse(
                d.getId(),
                d.getCompra().getId(),
                d.getCompra().getUsuario().getUsername(),
                d.getCompra().getTotal(),
                d.getMotivo(),
                d.getEstado(),
                d.getFechaSolicitud(),
                d.getFechaResolucion(),
                d.getObservacion());
    }
}

package com.servidor.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

/** Reporte R2: ventas del periodo para el administrador (RF-09). */
public record ReporteVentas(
        LocalDate desde,
        LocalDate hasta,
        BigDecimal totalVentas,
        long pedidos,
        BigDecimal ticketPromedio,
        long cuponesUsados,
        BigDecimal descuentosOtorgados,
        Map<String, BigDecimal> ventasPorPlataforma,
        Map<LocalDate, BigDecimal> ventasPorDia) {
}

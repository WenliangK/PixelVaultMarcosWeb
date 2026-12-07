package com.servidor.dto;

import java.util.List;

/** Reporte R3: stock por juego con su estado (RF-09). */
public record ReporteInventario(
        int umbralPocasUnidades,
        long totalJuegos,
        long agotados,
        long pocasUnidades,
        long disponibles,
        List<Item> juegos) {

    public record Item(Long id, String nombre, String plataforma, int stock, String estado) {}
}

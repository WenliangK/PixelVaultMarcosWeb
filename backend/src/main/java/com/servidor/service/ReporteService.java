package com.servidor.service;

import com.servidor.dto.ReporteInventario;
import com.servidor.dto.ReporteVentas;

import java.time.LocalDate;

public interface ReporteService {
    ReporteVentas ventas(LocalDate desde, LocalDate hasta);
    ReporteInventario inventario();
}

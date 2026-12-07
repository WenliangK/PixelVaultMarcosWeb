package com.servidor.controller;

import com.servidor.dto.DevolucionResponse;
import com.servidor.dto.ReporteInventario;
import com.servidor.dto.ReporteVentas;
import com.servidor.dto.ResolverDevolucionRequest;
import com.servidor.service.DevolucionService;
import com.servidor.service.ReporteService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/** Operaciones de administracion; SecurityConfig exige el rol ADMIN en /api/admin/**. */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final DevolucionService devolucionService;
    private final ReporteService reporteService;

    public AdminController(DevolucionService devolucionService, ReporteService reporteService) {
        this.devolucionService = devolucionService;
        this.reporteService = reporteService;
    }

    /** CU-08: lista las solicitudes, opcionalmente filtradas por estado (?estado=PENDIENTE). */
    @GetMapping("/devoluciones")
    public List<DevolucionResponse> devoluciones(@RequestParam(required = false) String estado) {
        return devolucionService.listarTodas(estado);
    }

    /** CU-08: aprueba o rechaza una solicitud pendiente. */
    @PutMapping("/devoluciones/{id}")
    public DevolucionResponse resolver(@PathVariable Long id, @Valid @RequestBody ResolverDevolucionRequest request) {
        return devolucionService.resolver(id, request);
    }

    /** R2: reporte de ventas (?desde=2026-12-01&hasta=2026-12-31, ambos opcionales). */
    @GetMapping("/reportes/ventas")
    public ReporteVentas ventas(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return reporteService.ventas(desde, hasta);
    }

    /** R3: reporte de inventario con estado Agotado, Pocas unidades o Disponible. */
    @GetMapping("/reportes/inventario")
    public ReporteInventario inventario() {
        return reporteService.inventario();
    }
}

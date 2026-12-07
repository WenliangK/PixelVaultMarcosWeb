package com.servidor.controller;

import com.servidor.dto.DevolucionRequest;
import com.servidor.dto.DevolucionResponse;
import com.servidor.service.DevolucionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Devoluciones del cliente autenticado (RF-08, CU-06). */
@RestController
@RequestMapping("/api/devoluciones")
public class DevolucionController {

    private final DevolucionService devolucionService;

    public DevolucionController(DevolucionService devolucionService) {
        this.devolucionService = devolucionService;
    }

    @PostMapping
    public ResponseEntity<DevolucionResponse> solicitar(@Valid @RequestBody DevolucionRequest request,
                                                        HttpServletRequest httpRequest) {
        Long usuarioId = (Long) httpRequest.getAttribute("usuarioId");
        return ResponseEntity.status(HttpStatus.CREATED).body(devolucionService.solicitar(usuarioId, request));
    }

    @GetMapping
    public List<DevolucionResponse> misDevoluciones(HttpServletRequest httpRequest) {
        Long usuarioId = (Long) httpRequest.getAttribute("usuarioId");
        return devolucionService.listarPorUsuario(usuarioId);
    }
}

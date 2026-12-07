package com.servidor.service;

import com.servidor.dto.DevolucionRequest;
import com.servidor.dto.DevolucionResponse;
import com.servidor.dto.ResolverDevolucionRequest;

import java.util.List;

public interface DevolucionService {
    DevolucionResponse solicitar(Long usuarioId, DevolucionRequest request);
    List<DevolucionResponse> listarPorUsuario(Long usuarioId);
    List<DevolucionResponse> listarTodas(String estado);
    DevolucionResponse resolver(Long devolucionId, ResolverDevolucionRequest request);
}

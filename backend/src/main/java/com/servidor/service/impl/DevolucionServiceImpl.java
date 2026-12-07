package com.servidor.service.impl;

import com.servidor.dto.DevolucionRequest;
import com.servidor.dto.DevolucionResponse;
import com.servidor.dto.ResolverDevolucionRequest;
import com.servidor.model.Compra;
import com.servidor.model.DetalleCompra;
import com.servidor.model.Devolucion;
import com.servidor.model.Juego;
import com.servidor.repository.CompraRepository;
import com.servidor.repository.DevolucionRepository;
import com.servidor.service.DevolucionService;
import com.servidor.service.NegocioException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Reglas de devolucion (RF-08):
 * - Solo el duenio de la compra puede solicitarla.
 * - Plazo maximo de PLAZO_DIAS dias desde la compra.
 * - Una compra no puede tener dos solicitudes pendientes o aprobadas.
 * - Al aprobarla, la compra pasa a DEVUELTA y el stock se repone.
 */
@Service
public class DevolucionServiceImpl implements DevolucionService {

    public static final int PLAZO_DIAS = 7;
    public static final String COMPRA_DEVUELTA = "DEVUELTA";

    private final DevolucionRepository devolucionRepository;
    private final CompraRepository compraRepository;

    public DevolucionServiceImpl(DevolucionRepository devolucionRepository, CompraRepository compraRepository) {
        this.devolucionRepository = devolucionRepository;
        this.compraRepository = compraRepository;
    }

    @Override
    @Transactional
    public DevolucionResponse solicitar(Long usuarioId, DevolucionRequest request) {
        Compra compra = compraRepository.findById(request.getCompraId())
                .filter(c -> c.getUsuario() != null && c.getUsuario().getId().equals(usuarioId))
                .orElseThrow(() -> new NegocioException("Compra no encontrada"));

        if (COMPRA_DEVUELTA.equals(compra.getEstado())) {
            throw new NegocioException("La compra ya fue devuelta");
        }
        if (compra.getFechaCompra() != null
                && compra.getFechaCompra().isBefore(LocalDateTime.now().minusDays(PLAZO_DIAS))) {
            throw new NegocioException("El plazo de devolucion es de " + PLAZO_DIAS + " dias");
        }
        if (devolucionRepository.existsByCompraIdAndEstadoIn(compra.getId(),
                List.of(Devolucion.PENDIENTE, Devolucion.APROBADA))) {
            throw new NegocioException("Ya existe una solicitud de devolucion para esta compra");
        }

        Devolucion devolucion = new Devolucion(compra, request.getMotivo().trim());
        return DevolucionResponse.desde(devolucionRepository.save(devolucion));
    }

    @Override
    @Transactional(readOnly = true)
    public List<DevolucionResponse> listarPorUsuario(Long usuarioId) {
        return devolucionRepository.findByCompraUsuarioIdOrderByFechaSolicitudDesc(usuarioId).stream()
                .map(DevolucionResponse::desde)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DevolucionResponse> listarTodas(String estado) {
        List<Devolucion> devoluciones = (estado == null || estado.isBlank())
                ? devolucionRepository.findAllByOrderByFechaSolicitudDesc()
                : devolucionRepository.findByEstadoOrderByFechaSolicitudDesc(estado.trim().toUpperCase());
        return devoluciones.stream().map(DevolucionResponse::desde).toList();
    }

    @Override
    @Transactional
    public DevolucionResponse resolver(Long devolucionId, ResolverDevolucionRequest request) {
        Devolucion devolucion = devolucionRepository.findById(devolucionId)
                .orElseThrow(() -> new NegocioException("Solicitud de devolucion no encontrada"));

        if (!Devolucion.PENDIENTE.equals(devolucion.getEstado())) {
            throw new NegocioException("La solicitud ya fue resuelta");
        }
        String nuevoEstado = request.getEstado().trim().toUpperCase();
        if (!Devolucion.APROBADA.equals(nuevoEstado) && !Devolucion.RECHAZADA.equals(nuevoEstado)) {
            throw new NegocioException("El estado debe ser APROBADA o RECHAZADA");
        }

        devolucion.setEstado(nuevoEstado);
        devolucion.setObservacion(request.getObservacion());
        devolucion.setFechaResolucion(LocalDateTime.now());

        if (Devolucion.APROBADA.equals(nuevoEstado)) {
            Compra compra = devolucion.getCompra();
            compra.setEstado(COMPRA_DEVUELTA);
            for (DetalleCompra detalle : compra.getDetalles()) {
                Juego juego = detalle.getJuego();
                int stock = juego.getStock() == null ? 0 : juego.getStock();
                juego.setStock(stock + detalle.getCantidad());
            }
        }
        return DevolucionResponse.desde(devolucion);
    }
}

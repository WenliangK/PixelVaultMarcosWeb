package com.servidor.repository;

import com.servidor.model.Devolucion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface DevolucionRepository extends JpaRepository<Devolucion, Long> {
    List<Devolucion> findByCompraUsuarioIdOrderByFechaSolicitudDesc(Long usuarioId);
    List<Devolucion> findAllByOrderByFechaSolicitudDesc();
    List<Devolucion> findByEstadoOrderByFechaSolicitudDesc(String estado);
    boolean existsByCompraIdAndEstadoIn(Long compraId, Collection<String> estados);
}

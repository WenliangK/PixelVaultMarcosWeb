package com.servidor.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.servidor.model.Compra;

import java.util.List;

public interface CompraRepository extends JpaRepository<Compra, Long> {
    List<Compra> findByUsuarioIdOrderByFechaCompraDesc(Long usuarioId);

    /** Compras con sus detalles y juegos en una sola consulta, para los reportes (RF-09). */
    @Query("select distinct c from Compra c left join fetch c.detalles d left join fetch d.juego left join fetch c.cupon")
    List<Compra> findAllConDetalles();
}

package com.servidor.service.impl;

import com.servidor.dto.ReporteInventario;
import com.servidor.dto.ReporteVentas;
import com.servidor.model.Compra;
import com.servidor.model.DetalleCompra;
import com.servidor.model.Juego;
import com.servidor.repository.CompraRepository;
import com.servidor.repository.JuegoRepository;
import com.servidor.service.NegocioException;
import com.servidor.service.ReporteService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Reportes de administracion (RF-09): R2 ventas y R3 inventario. */
@Service
public class ReporteServiceImpl implements ReporteService {

    public static final int UMBRAL_POCAS_UNIDADES = 20;
    public static final String AGOTADO = "AGOTADO";
    public static final String POCAS_UNIDADES = "POCAS_UNIDADES";
    public static final String DISPONIBLE = "DISPONIBLE";

    private final CompraRepository compraRepository;
    private final JuegoRepository juegoRepository;

    public ReporteServiceImpl(CompraRepository compraRepository, JuegoRepository juegoRepository) {
        this.compraRepository = compraRepository;
        this.juegoRepository = juegoRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public ReporteVentas ventas(LocalDate desde, LocalDate hasta) {
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new NegocioException("La fecha inicial no puede ser posterior a la final");
        }

        // Solo cuentan las compras vigentes: las devueltas no son ventas.
        List<Compra> compras = compraRepository.findAllConDetalles().stream()
                .filter(c -> "COMPLETADA".equals(c.getEstado()))
                .filter(c -> c.getFechaCompra() != null)
                .filter(c -> desde == null || !c.getFechaCompra().toLocalDate().isBefore(desde))
                .filter(c -> hasta == null || !c.getFechaCompra().toLocalDate().isAfter(hasta))
                .toList();

        BigDecimal total = BigDecimal.ZERO;
        BigDecimal descuentos = BigDecimal.ZERO;
        long cupones = 0;
        Map<String, BigDecimal> porPlataforma = new TreeMap<>();
        Map<LocalDate, BigDecimal> porDia = new TreeMap<>();

        for (Compra c : compras) {
            total = total.add(c.getTotal());
            descuentos = descuentos.add(c.getDescuentoAplicado() == null ? BigDecimal.ZERO : c.getDescuentoAplicado());
            if (c.getCupon() != null) cupones++;
            porDia.merge(c.getFechaCompra().toLocalDate(), c.getTotal(), BigDecimal::add);
            for (DetalleCompra d : c.getDetalles()) {
                String plataforma = d.getJuego().getPlataformaGrupo() == null ? "otros" : d.getJuego().getPlataformaGrupo();
                BigDecimal linea = d.getPrecioUnitario().multiply(BigDecimal.valueOf(d.getCantidad()));
                porPlataforma.merge(plataforma, linea, BigDecimal::add);
            }
        }

        // Plataformas ordenadas de mayor a menor venta (antes de descuentos).
        Map<String, BigDecimal> plataformasOrdenadas = new LinkedHashMap<>();
        porPlataforma.entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .forEach(e -> plataformasOrdenadas.put(e.getKey(), e.getValue()));

        BigDecimal ticket = compras.isEmpty()
                ? BigDecimal.ZERO
                : total.divide(BigDecimal.valueOf(compras.size()), 2, RoundingMode.HALF_UP);

        return new ReporteVentas(desde, hasta, total, compras.size(), ticket, cupones, descuentos,
                plataformasOrdenadas, porDia);
    }

    @Override
    @Transactional(readOnly = true)
    public ReporteInventario inventario() {
        List<ReporteInventario.Item> items = juegoRepository.findAll().stream()
                .map(this::aItem)
                .sorted(Comparator.comparingInt(ReporteInventario.Item::stock)
                        .thenComparing(ReporteInventario.Item::nombre))
                .toList();

        long agotados = items.stream().filter(i -> AGOTADO.equals(i.estado())).count();
        long pocas = items.stream().filter(i -> POCAS_UNIDADES.equals(i.estado())).count();
        return new ReporteInventario(UMBRAL_POCAS_UNIDADES, items.size(), agotados, pocas,
                items.size() - agotados - pocas, items);
    }

    private ReporteInventario.Item aItem(Juego j) {
        int stock = j.getStock() == null ? 0 : j.getStock();
        return new ReporteInventario.Item(j.getId(), j.getNombre(), j.getPlataforma(), stock, estadoStock(stock));
    }

    public static String estadoStock(int stock) {
        if (stock <= 0) return AGOTADO;
        if (stock < UMBRAL_POCAS_UNIDADES) return POCAS_UNIDADES;
        return DISPONIBLE;
    }
}

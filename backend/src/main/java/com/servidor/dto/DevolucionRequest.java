package com.servidor.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class DevolucionRequest {

    @NotNull(message = "Indica la compra a devolver")
    private Long compraId;

    @NotBlank(message = "El motivo es obligatorio")
    @Size(max = 300, message = "El motivo admite como maximo 300 caracteres")
    private String motivo;

    public Long getCompraId() { return compraId; }
    public void setCompraId(Long compraId) { this.compraId = compraId; }

    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
}

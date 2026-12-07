package com.servidor.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class ResolverDevolucionRequest {

    @NotBlank(message = "El estado es obligatorio")
    @Pattern(regexp = "APROBADA|RECHAZADA", message = "El estado debe ser APROBADA o RECHAZADA")
    private String estado;

    @Size(max = 300, message = "La observacion admite como maximo 300 caracteres")
    private String observacion;

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public String getObservacion() { return observacion; }
    public void setObservacion(String observacion) { this.observacion = observacion; }
}

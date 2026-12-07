package com.servidor.security;

import com.servidor.config.SecurityConfig;
import com.servidor.controller.AdminController;
import com.servidor.controller.DevolucionController;
import com.servidor.controller.JuegoController;
import com.servidor.dto.ReporteInventario;
import com.servidor.service.DevolucionService;
import com.servidor.service.JuegoService;
import com.servidor.service.ReporteService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Autenticacion y autorizacion con Spring Security: 401 sin token, 403 sin rol, 200 con rol (RNF-06). */
@WebMvcTest(controllers = {AdminController.class, DevolucionController.class, JuegoController.class})
@Import({SecurityConfig.class, JwtUtil.class})
class SeguridadEndpointsTest {

    @Autowired private MockMvc mvc;
    @Autowired private JwtUtil jwtUtil;

    @MockBean private ReporteService reporteService;
    @MockBean private DevolucionService devolucionService;
    @MockBean private JuegoService juegoService;

    private String token(String rol) {
        return "Bearer " + jwtUtil.generarToken(1L, "ana@correo.com", rol);
    }

    @Test
    void catalogo_esPublico() throws Exception {
        when(juegoService.filtrarPorPlataforma(null)).thenReturn(List.of());
        mvc.perform(get("/api/juegos")).andExpect(status().isOk());
    }

    @Test
    void reportes_sinToken_responde401() throws Exception {
        mvc.perform(get("/api/admin/reportes/inventario"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void reportes_conTokenInvalido_responde401() throws Exception {
        mvc.perform(get("/api/admin/reportes/inventario").header("Authorization", "Bearer no-es-un-jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void reportes_conRolCliente_responde403() throws Exception {
        mvc.perform(get("/api/admin/reportes/inventario").header("Authorization", token("CLIENTE")))
                .andExpect(status().isForbidden());
    }

    @Test
    void reportes_conRolAdmin_responde200() throws Exception {
        when(reporteService.inventario()).thenReturn(new ReporteInventario(20, 0, 0, 0, 0, List.of()));
        mvc.perform(get("/api/admin/reportes/inventario").header("Authorization", token("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.umbralPocasUnidades").value(20));
    }

    @Test
    void devoluciones_sinToken_responde401_yConCliente_responde200() throws Exception {
        mvc.perform(get("/api/devoluciones")).andExpect(status().isUnauthorized());
        when(devolucionService.listarPorUsuario(1L)).thenReturn(List.of());
        mvc.perform(get("/api/devoluciones").header("Authorization", token("CLIENTE")))
                .andExpect(status().isOk());
    }

    @Test
    void cors_permiteElFrontend_yRechazaOtrosOrigenes() throws Exception {
        // MockMvc atiende en http://localhost, por eso se prueba con el origen de Live Server.
        mvc.perform(options("/api/juegos")
                        .header("Origin", "http://localhost:5500")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5500"));

        mvc.perform(options("/api/juegos")
                        .header("Origin", "http://sitio-malicioso.example")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
    }
}

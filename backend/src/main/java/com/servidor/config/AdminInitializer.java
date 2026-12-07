package com.servidor.config;

import com.servidor.model.Usuario;
import com.servidor.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Crea (o promueve) la cuenta de administrador al arrancar, a partir de variables de entorno.
 * Si PIXELVAULT_ADMIN_USERNAME o PIXELVAULT_ADMIN_PASSWORD no estan definidas, no hace nada:
 * ninguna clave de administrador queda escrita en el repositorio.
 */
@Component
public class AdminInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInitializer.class);

    private final UsuarioRepository usuarioRepository;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Value("${pixelvault.admin.username:}")
    private String adminUsername;

    @Value("${pixelvault.admin.password:}")
    private String adminPassword;

    public AdminInitializer(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (adminUsername.isBlank() || adminPassword.isBlank()) {
            log.info("Sin PIXELVAULT_ADMIN_USERNAME/PASSWORD: no se crea cuenta de administrador.");
            return;
        }
        Usuario admin = usuarioRepository.findByUsername(adminUsername)
                .orElseGet(() -> new Usuario(adminUsername, passwordEncoder.encode(adminPassword)));
        admin.setRol("ADMIN");
        usuarioRepository.save(admin);
        log.info("Cuenta de administrador lista: {}", adminUsername);
    }
}

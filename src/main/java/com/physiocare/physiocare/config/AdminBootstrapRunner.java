// src/main/java/com/physiocare/physiocare/config/AdminBootstrapRunner.java
package com.physiocare.physiocare.config;

import com.physiocare.physiocare.model.Admin;
import com.physiocare.physiocare.repository.AdminRepository;
import com.physiocare.physiocare.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/**
 * Se ejecuta en CADA arranque de la aplicacion (sin @Profile, aplica
 * tanto en demo como en produccion). Es idempotente: si ya existe al
 * menos un ADMIN en la base de datos, no hace nada.
 *
 * En el primer arranque de todos (base de datos vacia), crea el
 * admin inicial. Si no se configura una contrasena via variable de
 * entorno, genera una temporal y la imprime UNA SOLA VEZ en el log.
 */
@Component
@Order(1)
@RequiredArgsConstructor
public class AdminBootstrapRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private final AdminRepository adminRepository;
    private final AuthService authService;

    @Value("${physiocare.admin.bootstrap.username:admin}")
    private String usernameBootstrap;

    @Value("${physiocare.admin.bootstrap.password:}")
    private String passwordBootstrap;

    @Value("${physiocare.admin.bootstrap.nombre:Administrador Inicial}")
    private String nombreBootstrap;

    @Override
    public void run(String... args) {
        if (!adminRepository.findAll().isEmpty()) {
            log.info("Bootstrap de admin omitido: ya existe al menos un administrador.");
            return;
        }

        String passwordFinal = (passwordBootstrap == null || passwordBootstrap.isBlank())
                ? generarPasswordTemporal(12)
                : passwordBootstrap;

        Admin admin = authService.registrarAdmin(usernameBootstrap, passwordFinal, nombreBootstrap);

        log.warn("=========================================================");
        log.warn(" ADMIN INICIAL CREADO (primer arranque, no volvera a pasar)");
        log.warn(" Usuario: {}", usernameBootstrap);
        if (passwordBootstrap == null || passwordBootstrap.isBlank()) {
            log.warn(" Contrasena temporal generada: {}", passwordFinal);
            log.warn(" CAMBIA esta contrasena despues de tu primer login.");
        } else {
            log.warn(" Contrasena: la configurada en physiocare.admin.bootstrap.password");
        }
        log.warn(" id_usuario: {}", admin.getUsuario().getIdUsuario());
        log.warn("=========================================================");
    }

    private String generarPasswordTemporal(int longitud) {
        String caracteres = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789#$!";
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder(longitud);
        for (int i = 0; i < longitud; i++) {
            sb.append(caracteres.charAt(random.nextInt(caracteres.length())));
        }
        return sb.toString();
    }
}
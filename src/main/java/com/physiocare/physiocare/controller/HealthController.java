package com.physiocare.physiocare.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * S1: endpoint de salud para Render (health check).
 * Público y deliberadamente sin tocar la base de datos: solo confirma
 * que la aplicación arrancó y responde.
 */
@RestController
public class HealthController {

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }
}
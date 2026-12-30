package com.physiocare.physiocare.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Límites en memoria: logins fallidos por IP y reservas públicas por IP y en total.
 * Se reinician al reiniciar el servidor y no se comparten entre instancias.
 */
@Component
public class LimiteIntentosFilter extends OncePerRequestFilter {

    private static final long CUARTO_DE_HORA = 15 * 60_000L;
    private static final long HORA = 60 * 60_000L;

    private final Map<String, Deque<Long>> registro = new ConcurrentHashMap<>();
    private final int maxLogin;
    private final int maxReservas;
    private final int maxReservasTotal;

    public LimiteIntentosFilter(@Value("${limite.login:10}") int maxLogin,
                                @Value("${limite.reservas:5}") int maxReservas,
                                @Value("${limite.reservas-total:40}") int maxReservasTotal) {
        this.maxLogin = maxLogin;
        this.maxReservas = maxReservas;
        this.maxReservasTotal = maxReservasTotal;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest peticion, HttpServletResponse respuesta,
                                    FilterChain cadena) throws ServletException, IOException {
        boolean post = "POST".equals(peticion.getMethod());
        String ruta = peticion.getRequestURI();
        String ip = peticion.getRemoteAddr();

        if (post && ruta.equals("/api/auth/login")) {
            String clave = "login:" + ip;
            if (contar(clave, CUARTO_DE_HORA) >= maxLogin) {
                rechazar(respuesta);
                return;
            }
            cadena.doFilter(peticion, respuesta);
            if (respuesta.getStatus() == 401) {
                anotar(clave);
            }
            return;
        }
        if (post && ruta.equals("/api/publico/reservas")) {
            String clave = "reserva:" + ip;
            if (contar(clave, HORA) >= maxReservas || contar("reserva:total", HORA) >= maxReservasTotal) {
                rechazar(respuesta);
                return;
            }
            cadena.doFilter(peticion, respuesta);
            if (respuesta.getStatus() == 201) {
                anotar(clave);
                anotar("reserva:total");
            }
            return;
        }
        cadena.doFilter(peticion, respuesta);
    }

    private int contar(String clave, long ventana) {
        Deque<Long> marcas = registro.computeIfAbsent(clave, k -> new ArrayDeque<>());
        synchronized (marcas) {
            long limite = System.currentTimeMillis() - ventana;
            while (!marcas.isEmpty() && marcas.peekFirst() < limite) {
                marcas.pollFirst();
            }
            return marcas.size();
        }
    }

    private void anotar(String clave) {
        Deque<Long> marcas = registro.computeIfAbsent(clave, k -> new ArrayDeque<>());
        synchronized (marcas) {
            marcas.addLast(System.currentTimeMillis());
        }
    }

    private void rechazar(HttpServletResponse respuesta) throws IOException {
        respuesta.setStatus(429);
        respuesta.setContentType("application/json;charset=UTF-8");
        respuesta.getWriter().write("{\"status\":429,\"mensaje\":\"Demasiados intentos. Espera unos minutos.\"}");
    }
}

package com.physiocare.physiocare;

import com.physiocare.physiocare.config.LimiteIntentosFilter;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LimiteIntentosFilterTest {

    @Test
    void bloqueaDespuesDeVariosLoginsFallidos() throws Exception {
        var filtro = new LimiteIntentosFilter(2, 5, 40);
        int[] esperados = {401, 401, 429};

        for (int esperado : esperados) {
            var peticion = new MockHttpServletRequest("POST", "/api/auth/login");
            var respuesta = new MockHttpServletResponse();
            filtro.doFilter(peticion, respuesta, (req, res) -> ((HttpServletResponse) res).setStatus(401));
            assertEquals(esperado, respuesta.getStatus());
        }
    }
}

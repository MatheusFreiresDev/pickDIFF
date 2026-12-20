package io.github.matheusfreiresdev.pickdiff.pool;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Só o texto do resumo: não precisa abrir janela. */
class PoolViewTest {

    @Test
    @DisplayName("resumo no plural")
    void plural() {
        assertEquals("6 campeões em 4 rotas", PoolView.countText(6, 4));
    }

    @Test
    @DisplayName("resumo no singular")
    void singular() {
        assertEquals("1 campeão em 1 rota", PoolView.countText(1, 1));
    }
}

package io.github.matheusfreiresdev.pickdiff.pool;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.matheusfreiresdev.pickdiff.history.PlayerStats;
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

    @Test
    @DisplayName("desempenho real com KDA em vírgula")
    void statsText() {
        assertEquals("12 partidas · 58% · KDA 3,1",
                PoolView.statsText(new PlayerStats.Record(12, 7, 40, 26, 41)));
        assertEquals("1 partida · 100% · KDA 8,0", PoolView.statsText(new PlayerStats.Record(1, 1, 3, 0, 5)));
    }
}

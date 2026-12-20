package io.github.matheusfreiresdev.pickdiff.app;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WindowBoundsTest {

    // Área útil (sem a barra de tarefas) de monitores Full HD
    private static final WindowBounds MONITOR_PRINCIPAL = new WindowBounds(0, 0, 1920, 1040);
    private static final WindowBounds MONITOR_DIREITA = new WindowBounds(1920, 0, 1920, 1040);

    @Test
    @DisplayName("janela inteira dentro do monitor é alcançável")
    void janelaDentroDoMonitor() {
        WindowBounds janela = new WindowBounds(100, 100, 496, 759);

        assertTrue(janela.isReachableOn(List.of(MONITOR_PRINCIPAL)));
    }

    @Test
    @DisplayName("janela no segundo monitor é alcançável enquanto ele está conectado")
    void janelaNoSegundoMonitorConectado() {
        WindowBounds janela = new WindowBounds(2500, 100, 496, 759);

        assertTrue(janela.isReachableOn(List.of(MONITOR_PRINCIPAL, MONITOR_DIREITA)));
    }

    @Test
    @DisplayName("janela num monitor desconectado não é alcançável")
    void janelaEmMonitorDesconectado() {
        WindowBounds janela = new WindowBounds(2500, 100, 496, 759);

        assertFalse(janela.isReachableOn(List.of(MONITOR_PRINCIPAL)));
    }

    @Test
    @DisplayName("posição de janela minimizada no Windows (-32000) não é alcançável")
    void janelaMinimizadaNoWindows() {
        WindowBounds janela = new WindowBounds(-32000, -32000, 160, 28);

        assertFalse(janela.isReachableOn(List.of(MONITOR_PRINCIPAL)));
    }

    @Test
    @DisplayName("janela parcialmente fora pela direita continua alcançável se sobra barra de título")
    void janelaParcialmenteForaPelaDireita() {
        // 150 px da largura ainda dentro do monitor
        WindowBounds janela = new WindowBounds(1770, 100, 496, 759);

        assertTrue(janela.isReachableOn(List.of(MONITOR_PRINCIPAL)));
    }

    @Test
    @DisplayName("janela quase toda fora pela direita não é alcançável")
    void janelaQuaseTodaForaPelaDireita() {
        // só 50 px dentro: menos que o mínimo de 100
        WindowBounds janela = new WindowBounds(1870, 100, 496, 759);

        assertFalse(janela.isReachableOn(List.of(MONITOR_PRINCIPAL)));
    }

    @Test
    @DisplayName("barra de título acima da tela não é alcançável, mesmo com o corpo visível")
    void barraDeTituloAcimaDaTela() {
        WindowBounds janela = new WindowBounds(100, -50, 496, 759);

        assertFalse(janela.isReachableOn(List.of(MONITOR_PRINCIPAL)));
    }

    @Test
    @DisplayName("sem nenhum monitor informado, nada é alcançável")
    void semMonitores() {
        WindowBounds janela = new WindowBounds(100, 100, 496, 759);

        assertFalse(janela.isReachableOn(List.of()));
    }
}

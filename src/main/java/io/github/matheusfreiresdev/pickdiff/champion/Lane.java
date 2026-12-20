package io.github.matheusfreiresdev.pickdiff.champion;

/**
 * Rota do mapa, com os mesmos nomes do cliente em pt_BR (docs/mvp.md, H2).
 *
 * <p>Fica no pacote champion porque não é só da pool: o draft (Etapa 08) e a
 * base curada (Etapa 05b) também falam em rotas.
 */
public enum Lane {
    TOP("Topo"),
    JUNGLE("Caçador"),
    MID("Meio"),
    BOTTOM("Atirador"),
    SUPPORT("Suporte");

    private final String displayName;

    Lane(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}

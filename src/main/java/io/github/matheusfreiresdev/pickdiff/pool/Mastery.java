package io.github.matheusfreiresdev.pickdiff.pool;

/** Nível de domínio do jogador com um campeão (docs/mvp.md, H2). */
public enum Mastery {
    LEARNING(1, "Aprendendo"),
    COMFORTABLE(2, "Confortável"),
    MAIN(3, "Main");

    private final int level;
    private final String displayName;

    Mastery(int level, String displayName) {
        this.level = level;
        this.displayName = displayName;
    }

    /** 1 a 3: quantos pontos aparecem cheios (●●○). */
    public int level() {
        return level;
    }

    public String displayName() {
        return displayName;
    }
}

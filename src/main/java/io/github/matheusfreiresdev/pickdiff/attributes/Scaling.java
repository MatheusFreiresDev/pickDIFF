package io.github.matheusfreiresdev.pickdiff.attributes;

/** Em que fase da partida o campeão é mais forte. */
public enum Scaling {
    EARLY("Início"),
    MID("Meio"),
    LATE("Final");

    private final String displayName;

    Scaling(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}

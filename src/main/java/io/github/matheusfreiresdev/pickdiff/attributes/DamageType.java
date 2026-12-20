package io.github.matheusfreiresdev.pickdiff.attributes;

/** Tipo de dano principal. MIXED conta meio a meio no perfil do time. */
public enum DamageType {
    AD(1.0),
    AP(0.0),
    MIXED(0.5);

    /** Quanto este campeão "pesa" para o lado físico (1 = só AD). */
    private final double physicalShare;

    DamageType(double physicalShare) {
        this.physicalShare = physicalShare;
    }

    public double physicalShare() {
        return physicalShare;
    }
}

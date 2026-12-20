package io.github.matheusfreiresdev.pickdiff.champion;

import java.util.Optional;

/**
 * Classe de campeão, como o Data Dragon informa no campo "tags".
 *
 * <p>O Data Dragon manda as tags em inglês mesmo em pt_BR; o nome em
 * português fica aqui.
 *
 * <p>A ordem das constantes é a ordem de exibição (chips do seletor e tooltip),
 * a mesma do mockup.
 */
public enum ChampionClass {
    FIGHTER("Fighter", "Lutador"),
    MAGE("Mage", "Mago"),
    TANK("Tank", "Tanque"),
    ASSASSIN("Assassin", "Assassino"),
    MARKSMAN("Marksman", "Atirador"),
    SUPPORT("Support", "Suporte");

    private final String riotTag;
    private final String displayName;

    ChampionClass(String riotTag, String displayName) {
        this.riotTag = riotTag;
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    /** Vazio se a Riot criar uma tag nova que ainda não conhecemos. */
    public static Optional<ChampionClass> fromRiotTag(String tag) {
        for (ChampionClass championClass : values()) {
            if (championClass.riotTag.equals(tag)) {
                return Optional.of(championClass);
            }
        }
        return Optional.empty();
    }
}

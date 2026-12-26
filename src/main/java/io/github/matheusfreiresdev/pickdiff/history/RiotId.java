package io.github.matheusfreiresdev.pickdiff.history;

import java.util.Optional;

/**
 * Riot ID do jogador: "Nome#TAG". É o que o jogador conhece; a API troca
 * isso pelo PUUID, o identificador que as partidas usam.
 */
public record RiotId(String gameName, String tagLine) {

    public RiotId {
        if (gameName == null || gameName.isBlank() || tagLine == null || tagLine.isBlank()) {
            throw new IllegalArgumentException("Riot ID precisa de nome e tag: Nome#TAG");
        }
        gameName = gameName.strip();
        tagLine = tagLine.strip();
    }

    /** Lê "Nome#TAG". Vazio se o texto não tiver as duas partes. */
    public static Optional<RiotId> parse(String text) {
        if (text == null) {
            return Optional.empty();
        }
        int hash = text.lastIndexOf('#'); // o nome pode ter espaços, mas a tag vem depois do último #
        if (hash <= 0 || hash == text.length() - 1) {
            return Optional.empty();
        }
        String name = text.substring(0, hash);
        String tag = text.substring(hash + 1);
        if (name.isBlank() || tag.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(new RiotId(name, tag));
    }

    /** Riot IDs não diferenciam maiúsculas: "Fulano#BR1" e "fulano#br1" são a mesma conta. */
    public boolean sameAs(String other) {
        return toString().equalsIgnoreCase(other);
    }

    @Override
    public String toString() {
        return gameName + "#" + tagLine;
    }
}

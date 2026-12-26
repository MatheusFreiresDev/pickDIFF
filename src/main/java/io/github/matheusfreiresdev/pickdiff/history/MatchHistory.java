package io.github.matheusfreiresdev.pickdiff.history;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * As partidas ranqueadas de uma conta, guardadas no PC.
 *
 * <p>Uma partida terminada nunca muda, então cada uma é baixada uma vez só.
 * A cada atualização entram apenas as novas, e o histórico vai crescendo.
 *
 * @param riotId  "Nome#TAG", como o jogador digitou
 * @param puuid   identificador da conta, guardado para não perguntar à API toda vez
 * @param matches da mais nova para a mais antiga
 */
public record MatchHistory(String riotId, String puuid, List<PlayerMatch> matches) {

    /** Teto para o arquivo não crescer sem limite: ~um ano jogando bastante. */
    public static final int MAX_MATCHES = 500;

    public MatchHistory {
        matches = List.copyOf(matches);
    }

    public Set<String> matchIds() {
        Set<String> ids = new HashSet<>();
        matches.forEach(match -> ids.add(match.matchId()));
        return ids;
    }

    /** Junta partidas novas às que já estavam, sem repetir, da mais nova para a mais antiga. */
    public MatchHistory with(List<PlayerMatch> newMatches) {
        Set<String> known = matchIds();
        List<PlayerMatch> all = new ArrayList<>(matches);
        for (PlayerMatch match : newMatches) {
            if (known.add(match.matchId())) {
                all.add(match);
            }
        }
        all.sort(Comparator.comparingLong(PlayerMatch::playedAt).reversed());
        return new MatchHistory(riotId, puuid, all.subList(0, Math.min(MAX_MATCHES, all.size())));
    }
}

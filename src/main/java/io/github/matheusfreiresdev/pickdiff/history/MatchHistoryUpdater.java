package io.github.matheusfreiresdev.pickdiff.history;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * Atualiza o histórico com as últimas partidas ranqueadas. Só baixa o que
 * ainda não está salvo: numa segunda atualização sem jogos novos, são
 * no máximo duas chamadas (conta já conhecida: só a lista de ids).
 */
public class MatchHistoryUpdater {

    public static final int MATCHES_PER_UPDATE = 20;

    private final RiotSource riot;
    private final MatchJsonParser parser = new MatchJsonParser();

    public MatchHistoryUpdater(RiotSource riot) {
        this.riot = riot;
    }

    /**
     * @param saved      o histórico salvo, se houver; é descartado se for de outra conta
     * @param onProgress (partidas baixadas, total a baixar), para a tela mostrar o andamento
     */
    public MatchHistory update(RiotId riotId, Optional<MatchHistory> saved, BiConsumer<Integer, Integer> onProgress) {
        Optional<MatchHistory> sameAccount = saved.filter(history -> riotId.sameAs(history.riotId()));
        String puuid = sameAccount.map(MatchHistory::puuid)
                .orElseGet(() -> parser.parsePuuid(riot.accountByRiotId(riotId)));
        MatchHistory base = sameAccount.orElseGet(() -> new MatchHistory(riotId.toString(), puuid, List.of()));

        Set<String> known = base.matchIds();
        List<String> missing = parser.parseMatchIds(riot.rankedMatchIds(puuid, MATCHES_PER_UPDATE)).stream()
                .filter(id -> !known.contains(id))
                .toList();

        List<PlayerMatch> fetched = new ArrayList<>();
        for (int i = 0; i < missing.size(); i++) {
            onProgress.accept(i, missing.size());
            parser.parseMatch(riot.match(missing.get(i)), puuid).ifPresent(fetched::add);
        }
        onProgress.accept(missing.size(), missing.size());
        return base.with(fetched);
    }
}

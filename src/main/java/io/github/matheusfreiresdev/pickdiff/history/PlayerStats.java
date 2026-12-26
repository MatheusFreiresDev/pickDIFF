package io.github.matheusfreiresdev.pickdiff.history;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.IntFunction;

/**
 * Desempenho do jogador calculado das próprias partidas: por campeão e por
 * matchup (o seu campeão contra o inimigo da mesma rota).
 *
 * <p>Os mapas usam o id do Data Dragon ("Sejuani"), o mesmo da pool e do draft.
 */
public record PlayerStats(Map<String, Record> byChampion, Map<String, Map<String, Record>> matchups) {

    public static final PlayerStats EMPTY = new PlayerStats(Map.of(), Map.of());

    public PlayerStats {
        byChampion = Map.copyOf(byChampion);
        Map<String, Map<String, Record>> copy = new HashMap<>();
        matchups.forEach((champion, opponents) -> copy.put(champion, Map.copyOf(opponents)));
        matchups = Map.copyOf(copy);
    }

    /**
     * @param idForKey converte o número do campeão no id ("31" → "Chogath");
     *                 vazio para um campeão que o catálogo ainda não conhece
     */
    public static PlayerStats of(List<PlayerMatch> matches, IntFunction<Optional<String>> idForKey) {
        Map<String, Record> byChampion = new HashMap<>();
        Map<String, Map<String, Record>> matchups = new HashMap<>();
        for (PlayerMatch match : matches) {
            Optional<String> champion = idForKey.apply(match.championKey());
            if (champion.isEmpty()) {
                continue;
            }
            byChampion.merge(champion.get(), Record.of(match), Record::plus);
            if (match.hasOpponent()) {
                idForKey.apply(match.opponentKey()).ifPresent(opponent -> matchups
                        .computeIfAbsent(champion.get(), key -> new HashMap<>())
                        .merge(opponent, Record.of(match), Record::plus));
            }
        }
        return new PlayerStats(byChampion, matchups);
    }

    public Optional<Record> champion(String championId) {
        return Optional.ofNullable(byChampion.get(championId));
    }

    public Optional<Record> matchup(String championId, String opponentId) {
        return Optional.ofNullable(matchups.getOrDefault(championId, Map.of()).get(opponentId));
    }

    public boolean isEmpty() {
        return byChampion.isEmpty();
    }

    /** Partidas, vitórias e KDA somados. */
    public record Record(int games, int wins, int kills, int deaths, int assists) {

        static Record of(PlayerMatch match) {
            return new Record(1, match.win() ? 1 : 0, match.kills(), match.deaths(), match.assists());
        }

        Record plus(Record other) {
            return new Record(games + other.games, wins + other.wins,
                    kills + other.kills, deaths + other.deaths, assists + other.assists);
        }

        public int losses() {
            return games - wins;
        }

        public double winRate() {
            return games == 0 ? 0 : (double) wins / games;
        }

        /** (abates + assistências) / mortes; sem mortes, divide por 1, como os sites de estatística. */
        public double kda() {
            return (double) (kills + assists) / Math.max(1, deaths);
        }
    }
}

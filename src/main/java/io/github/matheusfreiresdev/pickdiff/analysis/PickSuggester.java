package io.github.matheusfreiresdev.pickdiff.analysis;

import io.github.matheusfreiresdev.pickdiff.analysis.Suggestion.Kind;
import io.github.matheusfreiresdev.pickdiff.analysis.Suggestion.Reason;
import io.github.matheusfreiresdev.pickdiff.attributes.AttributesCatalog;
import io.github.matheusfreiresdev.pickdiff.attributes.ChampionAttributes;
import io.github.matheusfreiresdev.pickdiff.attributes.Scaling;
import io.github.matheusfreiresdev.pickdiff.champion.Champion;
import io.github.matheusfreiresdev.pickdiff.champion.Lane;
import io.github.matheusfreiresdev.pickdiff.counters.CounterLookup;
import io.github.matheusfreiresdev.pickdiff.counters.CounterTable;
import io.github.matheusfreiresdev.pickdiff.history.PlayerStats;
import io.github.matheusfreiresdev.pickdiff.pool.Mastery;
import io.github.matheusfreiresdev.pickdiff.pool.Pool;
import io.github.matheusfreiresdev.pickdiff.pool.PoolEntry;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Motor de sugestões, versão mínima (H6).
 *
 * <p>Pontuação com regras explícitas e testáveis, sem "caixa-preta". Cada
 * regra que pesa na nota também vira uma justificativa na tela, então o
 * jogador sempre vê por que um campeão subiu ou desceu.
 *
 * <p>Olha o domínio do jogador, o próprio time e, com peso menor, o time
 * inimigo. Isso amplia a decisão original da H6 (mvp.md), a pedido do usuário.
 *
 * <p>Com o histórico de partidas, também olha o desempenho real do jogador:
 * a taxa de vitória com o campeão e o resultado contra o oponente provável.
 * Sempre mostrando quantas partidas, e só a partir de um mínimo.
 */
public class PickSuggester {

    public static final int MAX_SUGGESTIONS = 3;

    // Pesos: o domínio vale mais que qualquer ajuste de composição sozinho,
    // porque um campeão que você joga bem costuma valer mais que um "encaixe".
    static final int POINTS_PER_MASTERY_LEVEL = 2;
    static final int SECONDARY_LANE_PENALTY = 1;
    static final int BALANCES_DAMAGE = 3;   // corrige um time desequilibrado
    static final int IMPROVES_DAMAGE = 2;   // aproxima de 50/50 um time que já estava ok
    static final int SKEWS_DAMAGE = 2;
    static final int ADDS_ENGAGE = 2;       // o time não tinha iniciação
    static final int IMPROVES_ENGAGE = 1;   // o time tinha, mas este inicia melhor
    static final int ADDS_CC = 1;
    static final int COMPLEMENTS_SCALING = 1;

    /** A partir de quantos aliados com dados faz sentido falar em tendência do time. */
    static final int MIN_ALLIES_FOR_DAMAGE_RULE = 2;
    static final double SKEWED_SHARE = 0.7;
    /** Mudança mínima (em fração) para dizer que o dano ficou "mais equilibrado". */
    static final double BALANCE_STEP = 0.05;
    static final int LOW_TEAM_CC = 3;
    static final int ENEMY_MATCHUP = 1;
    /** Quantos inimigos com o mesmo ritmo formam uma "tendência". */
    static final int ENEMY_TREND = 2;
    static final int HIGH_ENEMY_CC = 8;

    // Desempenho real: vale tanto quanto um nível de domínio, porque é dado e não opinião
    static final int PERSONAL_WINRATE = 2;
    static final int PERSONAL_MATCHUP = 2;
    /** Menos que isso é sorte ou azar, não tendência. */
    static final int MIN_GAMES_FOR_WINRATE = 3;
    static final int MIN_GAMES_FOR_MATCHUP = 2;
    static final double GOOD_WINRATE = 0.55;
    static final double BAD_WINRATE = 0.45;
    // Counters de elo alto: pesam mais que um nível de domínio, para trocar a sugestão
    static final int COUNTERED = 4;
    static final int FAVORED = 2;
    static final int MIN_GAMES_FOR_COUNTER = 15;
    static final double COUNTERED_WINRATE = 0.47;
    static final double FAVORED_WINRATE = 0.53;

    private final AttributesCatalog attributes;

    public PickSuggester(AttributesCatalog attributes) {
        this.attributes = attributes;
    }

    /**
     * @param allies  campeões já escolhidos pelo seu time (sem você)
     * @param enemies campeões já escolhidos pelo time inimigo
     * @param myLane  sua rota; vazio = considera a pool inteira
     */
    public List<Suggestion> suggest(List<String> allies, List<String> enemies, Pool pool, Optional<Lane> myLane) {
        return suggest(allies, enemies, List.of(), pool, myLane);
    }

    /**
     * @param bans campeões banidos: indisponíveis para os dois times, então
     *             nunca são sugeridos (e não entram no perfil de ninguém)
     */
    public List<Suggestion> suggest(List<String> allies, List<String> enemies, List<String> bans,
                                    Pool pool, Optional<Lane> myLane) {
        return suggest(allies, enemies, bans, pool, myLane, PlayerStats.EMPTY, Optional.empty());
    }

    /**
     * @param stats    desempenho nas partidas do jogador ({@link PlayerStats#EMPTY} se não houver)
     * @param opponent inimigo provável da sua rota (dedução da 8.2), para o matchup
     */
    public List<Suggestion> suggest(List<String> allies, List<String> enemies, List<String> bans,
                                    Pool pool, Optional<Lane> myLane, PlayerStats stats, Optional<Champion> opponent) {
        return suggest(allies, enemies, bans, pool, myLane, stats, opponent, CounterLookup.NONE);
    }

    /** @param counters quem vence quem em cada rota, em partidas de elo alto */
    public List<Suggestion> suggest(List<String> allies, List<String> enemies, List<String> bans,
                                    Pool pool, Optional<Lane> myLane, PlayerStats stats, Optional<Champion> opponent,
                                    CounterLookup counters) {
        Set<String> taken = new HashSet<>(allies);
        taken.addAll(enemies);
        taken.addAll(bans);
        TeamProfile team = TeamProfile.of(allies, attributes);
        TeamProfile enemy = TeamProfile.of(enemies, attributes);

        List<Suggestion> suggestions = new ArrayList<>();
        for (PoolEntry entry : pool.entries()) {
            if (taken.contains(entry.championId()) || !playsLane(entry, myLane)) {
                continue;
            }
            suggestions.add(score(entry, team, enemy, myLane, stats, opponent, counters));
        }
        suggestions.sort(Comparator.comparingInt(Suggestion::score).reversed()
                .thenComparing(s -> s.entry().mastery(), Comparator.reverseOrder())
                .thenComparing(s -> s.entry().championId()));
        return suggestions.stream().limit(MAX_SUGGESTIONS).toList();
    }

    private static boolean playsLane(PoolEntry entry, Optional<Lane> myLane) {
        return myLane.isEmpty()
                || entry.mainLane() == myLane.get()
                || entry.secondaryLane().equals(myLane);
    }

    private Suggestion score(PoolEntry entry, TeamProfile team, TeamProfile enemy, Optional<Lane> myLane,
                             PlayerStats stats, Optional<Champion> opponent, CounterLookup counters) {
        List<Reason> reasons = new ArrayList<>();
        int score = entry.mastery().level() * POINTS_PER_MASTERY_LEVEL;

        // O domínio já aparece no card (pontos + nome do nível); só o lado ruim vira texto
        if (entry.mastery() == Mastery.LEARNING) {
            reasons.add(new Reason(Kind.NEGATIVE, "Você ainda está aprendendo"));
        }
        if (myLane.isPresent() && entry.mainLane() != myLane.get()) {
            score -= SECONDARY_LANE_PENALTY;
            reasons.add(new Reason(Kind.NEGATIVE, "É sua rota secundária com ele"));
        }
        // Antes dos atributos: o desempenho real vale mesmo para campeão sem dados curados
        score += winRateRule(entry.championId(), stats, reasons);
        score += matchupRule(entry.championId(), stats, opponent, reasons);
        score += counterRule(entry, myLane, opponent, counters, reasons);

        Optional<ChampionAttributes> found = attributes.find(entry.championId());
        if (found.isEmpty()) {
            reasons.add(new Reason(Kind.WARNING, "Sem atributos curados: só o domínio foi considerado"));
            return new Suggestion(entry, score, reasons);
        }
        ChampionAttributes champion = found.get();

        score += damageRule(champion, team, reasons);
        score += engageRule(champion, team, reasons);
        score += ccRule(champion, team, reasons);
        score += scalingRule(champion, team, reasons);
        score += enemyRules(champion, team, enemy, reasons);
        return new Suggestion(entry, score, reasons);
    }

    /**
     * Counter do oponente da rota, em partidas reais de Challenger: quem perde
     * o confronto desce o bastante para outro campeão da pool subir.
     * Com menos de {@value #MIN_GAMES_FOR_COUNTER} partidas, não opina.
     */
    private static int counterRule(PoolEntry entry, Optional<Lane> myLane, Optional<Champion> opponent,
                                   CounterLookup counters, List<Reason> reasons) {
        if (opponent.isEmpty()) {
            return 0;
        }
        Lane lane = myLane.orElse(entry.mainLane());
        Optional<CounterTable.Duel> found = counters.duel(lane, entry.championId(), opponent.get().id());
        if (found.isEmpty() || found.get().games() < MIN_GAMES_FOR_COUNTER) {
            return 0;
        }
        CounterTable.Duel duel = found.get();
        int percent = (int) Math.round(duel.winRate() * 100);
        String sample = " (" + percent + "%, " + duel.games() + " partidas em elo alto)";
        if (duel.winRate() <= COUNTERED_WINRATE) {
            reasons.add(new Reason(Kind.NEGATIVE, opponent.get().name() + " costuma vencer esse confronto" + sample));
            return -COUNTERED;
        }
        if (duel.winRate() >= FAVORED_WINRATE) {
            reasons.add(new Reason(Kind.POSITIVE, "Costuma vencer " + opponent.get().name() + sample));
            return FAVORED;
        }
        return 0;
    }

    /** Taxa de vitória com o campeão, a partir de {@value #MIN_GAMES_FOR_WINRATE} partidas. */
    private static int winRateRule(String championId, PlayerStats stats, List<Reason> reasons) {
        Optional<PlayerStats.Record> found = stats.champion(championId)
                .filter(record -> record.games() >= MIN_GAMES_FOR_WINRATE);
        if (found.isEmpty()) {
            return 0;
        }
        PlayerStats.Record record = found.get();
        String text = percent(record.winRate()) + " de vitória com ele (" + games(record.games()) + ")";
        if (record.winRate() >= GOOD_WINRATE) {
            reasons.add(new Reason(Kind.POSITIVE, text));
            return PERSONAL_WINRATE;
        }
        if (record.winRate() <= BAD_WINRATE) {
            reasons.add(new Reason(Kind.NEGATIVE, "Só " + text));
            return -PERSONAL_WINRATE;
        }
        return 0; // entre 45% e 55%: nem bom nem ruim, não pesa
    }

    /** Resultado do jogador com este campeão contra o oponente provável da rota. */
    private static int matchupRule(String championId, PlayerStats stats, Optional<Champion> opponent,
                                   List<Reason> reasons) {
        if (opponent.isEmpty()) {
            return 0;
        }
        Optional<PlayerStats.Record> found = stats.matchup(championId, opponent.get().id())
                .filter(record -> record.games() >= MIN_GAMES_FOR_MATCHUP);
        if (found.isEmpty() || found.get().wins() == found.get().losses()) {
            return 0;
        }
        PlayerStats.Record record = found.get();
        String text = "Contra " + opponent.get().name() + ": " + record.wins() + "V–" + record.losses() + "D com ele";
        if (record.wins() > record.losses()) {
            reasons.add(new Reason(Kind.POSITIVE, text));
            return PERSONAL_MATCHUP;
        }
        reasons.add(new Reason(Kind.NEGATIVE, text));
        return -PERSONAL_MATCHUP;
    }

    private static String percent(double share) {
        return Math.round(share * 100) + "%";
    }

    private static String games(int count) {
        return count + (count == 1 ? " partida" : " partidas");
    }

    /**
     * Regras que olham o time inimigo. Usam só os atributos que a base tem
     * (dano, CC, iniciação, escalamento): não há dado de sustentação, mobilidade
     * ou alcance, então o motor não fala disso.
     */
    private int enemyRules(ChampionAttributes champion, TeamProfile team, TeamProfile enemy, List<Reason> reasons) {
        if (enemy.withData() == 0) {
            return 0;
        }
        int points = 0;

        // Iniciação forte do outro lado: quem tem controle consegue responder
        if (enemy.maxEngage() >= 3 && champion.cc() >= 2) {
            reasons.add(new Reason(Kind.POSITIVE, "Controle para responder à iniciação inimiga"));
            points += ENEMY_MATCHUP;
        }

        // Ritmo de jogo: punir o inimigo que precisa de tempo, ou sofrer contra quem é forte cedo
        int enemyLate = enemy.scaling().get(Scaling.LATE);
        int enemyEarly = enemy.scaling().get(Scaling.EARLY);
        if (enemyLate >= ENEMY_TREND && champion.scaling() == Scaling.EARLY) {
            reasons.add(new Reason(Kind.POSITIVE, "Pressiona cedo quem escala para o fim"));
            points += ENEMY_MATCHUP;
        } else if (enemyEarly >= ENEMY_TREND && champion.scaling() == Scaling.LATE
                && team.scaling().get(Scaling.EARLY) == 0) {
            reasons.add(new Reason(Kind.NEGATIVE, "Inimigos são fortes cedo, e ele e seu time precisam de tempo"));
            points -= ENEMY_MATCHUP;
        }

        // Muito controle do outro lado: aviso, sem nota (não temos dado de mobilidade/limpeza)
        if (enemy.totalCc() >= HIGH_ENEMY_CC && champion.engage() >= 3) {
            reasons.add(new Reason(Kind.WARNING, "Muito controle inimigo: iniciar é arriscado"));
        }

        // Dano inimigo concentrado num tipo: informativo, ajuda a planejar a build
        if (enemy.withData() >= MIN_ALLIES_FOR_DAMAGE_RULE && Math.abs(enemy.physicalShare() - 0.5) >= SKEWED_SHARE - 0.5) {
            String side = enemy.physicalShare() >= 0.5 ? "físico (AD)" : "mágico (AP)";
            reasons.add(new Reason(Kind.WARNING, "Dano inimigo quase todo " + side));
        }
        return points;
    }

    /**
     * Compara o dano do time antes e depois deste campeão: aproximar de 50/50
     * é bom; empurrar para 70% ou mais de um tipo é ruim (fácil de itemizar contra).
     */
    private int damageRule(ChampionAttributes champion, TeamProfile team, List<Reason> reasons) {
        if (team.withData() == 0) {
            return 0; // sem aliados ainda não há o que equilibrar
        }
        double before = team.physicalShare();
        double after = (before * team.withData() + champion.damage().physicalShare()) / (team.withData() + 1);
        double distanceBefore = Math.abs(before - 0.5);
        double distanceAfter = Math.abs(after - 0.5);
        String split = " (AD " + Math.round(after * 100) + " · AP " + Math.round((1 - after) * 100) + ")";
        boolean skewedBefore = team.withData() >= MIN_ALLIES_FOR_DAMAGE_RULE && distanceBefore >= SKEWED_SHARE - 0.5;
        boolean skewedAfter = distanceAfter >= SKEWED_SHARE - 0.5;
        String side = before >= 0.5 ? "AD" : "AP";

        if (distanceAfter < distanceBefore - BALANCE_STEP) {
            if (skewedBefore) {
                reasons.add(new Reason(Kind.POSITIVE, "Equilibra o dano: seu time está muito " + side + split));
                return BALANCES_DAMAGE;
            }
            reasons.add(new Reason(Kind.POSITIVE, "Equilibra o dano" + split));
            return IMPROVES_DAMAGE;
        }
        if (skewedAfter && distanceAfter >= distanceBefore) {
            String newSide = after >= 0.5 ? "AD" : "AP";
            reasons.add(new Reason(Kind.NEGATIVE, (skewedBefore ? "Deixa o time ainda mais " : "Deixa o time muito ")
                    + newSide + split));
            return -SKEWS_DAMAGE;
        }
        return 0;
    }

    private int engageRule(ChampionAttributes champion, TeamProfile team, List<Reason> reasons) {
        if (champion.engage() < 2 || champion.engage() <= team.maxEngage()) {
            return 0;
        }
        if (team.maxEngage() < 2) {
            reasons.add(new Reason(Kind.POSITIVE, "Adiciona iniciação, que falta ao time"));
            return ADDS_ENGAGE;
        }
        reasons.add(new Reason(Kind.POSITIVE, "Melhor iniciação do time ("
                + champion.engage() + "/" + ChampionAttributes.MAX_LEVEL + ")"));
        return IMPROVES_ENGAGE;
    }

    private int ccRule(ChampionAttributes champion, TeamProfile team, List<Reason> reasons) {
        if (champion.cc() < 2) {
            return 0;
        }
        if (team.totalCc() < LOW_TEAM_CC) {
            reasons.add(new Reason(Kind.POSITIVE, "Adiciona controle de grupo, que falta ao time"));
            return ADDS_CC;
        }
        // Informativo: o time já tem controle, então não pesa na nota
        reasons.add(new Reason(Kind.POSITIVE, "Bastante controle de grupo"));
        return 0;
    }

    /** Um time só de "fim de jogo" sofre no início, e vice-versa. */
    private int scalingRule(ChampionAttributes champion, TeamProfile team, List<Reason> reasons) {
        if (team.withData() < MIN_ALLIES_FOR_DAMAGE_RULE) {
            return 0;
        }
        if (champion.scaling() == Scaling.EARLY && team.scaling().get(Scaling.EARLY) == 0) {
            reasons.add(new Reason(Kind.POSITIVE, "Dá pressão no início de jogo, que falta ao time"));
            return COMPLEMENTS_SCALING;
        }
        if (champion.scaling() == Scaling.LATE && team.scaling().get(Scaling.LATE) == 0) {
            reasons.add(new Reason(Kind.POSITIVE, "Dá força no fim de jogo, que falta ao time"));
            return COMPLEMENTS_SCALING;
        }
        return 0;
    }
}

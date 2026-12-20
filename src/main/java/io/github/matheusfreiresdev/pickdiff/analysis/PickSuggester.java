package io.github.matheusfreiresdev.pickdiff.analysis;

import io.github.matheusfreiresdev.pickdiff.analysis.Suggestion.Kind;
import io.github.matheusfreiresdev.pickdiff.analysis.Suggestion.Reason;
import io.github.matheusfreiresdev.pickdiff.attributes.AttributesCatalog;
import io.github.matheusfreiresdev.pickdiff.attributes.ChampionAttributes;
import io.github.matheusfreiresdev.pickdiff.attributes.DamageType;
import io.github.matheusfreiresdev.pickdiff.champion.Lane;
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
 * <p>No MVP, as sugestões olham só para o próprio time e para o domínio do
 * jogador; o time inimigo aparece na análise, mas não muda a nota (mvp.md, H6).
 */
public class PickSuggester {

    public static final int MAX_SUGGESTIONS = 3;

    // Pesos: o domínio vale mais que qualquer ajuste de composição sozinho,
    // porque um campeão que você joga bem costuma valer mais que um "encaixe".
    static final int POINTS_PER_MASTERY_LEVEL = 2;
    static final int SECONDARY_LANE_PENALTY = 1;
    static final int BALANCES_DAMAGE = 3;
    static final int SKEWS_DAMAGE = 2;
    static final int ADDS_ENGAGE = 2;
    static final int ADDS_CC = 1;

    /** A partir de quantos aliados com dados faz sentido falar em "time muito AD". */
    static final int MIN_ALLIES_FOR_DAMAGE_RULE = 2;
    static final double SKEWED_SHARE = 0.7;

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
        Set<String> taken = new HashSet<>(allies);
        taken.addAll(enemies);
        TeamProfile team = TeamProfile.of(allies, attributes);

        List<Suggestion> suggestions = new ArrayList<>();
        for (PoolEntry entry : pool.entries()) {
            if (taken.contains(entry.championId()) || !playsLane(entry, myLane)) {
                continue;
            }
            suggestions.add(score(entry, team, myLane));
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

    private Suggestion score(PoolEntry entry, TeamProfile team, Optional<Lane> myLane) {
        List<Reason> reasons = new ArrayList<>();
        int score = entry.mastery().level() * POINTS_PER_MASTERY_LEVEL;

        if (entry.mastery() == Mastery.MAIN) {
            reasons.add(new Reason(Kind.POSITIVE, "Main na sua pool"));
        } else if (entry.mastery() == Mastery.LEARNING) {
            reasons.add(new Reason(Kind.NEGATIVE, "Você ainda está aprendendo"));
        }
        if (myLane.isPresent() && entry.mainLane() != myLane.get()) {
            score -= SECONDARY_LANE_PENALTY;
            reasons.add(new Reason(Kind.NEGATIVE, "É sua rota secundária com ele"));
        }

        Optional<ChampionAttributes> found = attributes.find(entry.championId());
        if (found.isEmpty()) {
            reasons.add(new Reason(Kind.WARNING, "Sem atributos curados: só o domínio foi considerado"));
            return new Suggestion(entry, score, reasons);
        }
        ChampionAttributes champion = found.get();

        // Equilíbrio de dano: só depois que o time já tem uma tendência clara
        if (team.withData() >= MIN_ALLIES_FOR_DAMAGE_RULE) {
            boolean teamTooPhysical = team.physicalShare() >= SKEWED_SHARE;
            boolean teamTooMagic = team.physicalShare() <= 1 - SKEWED_SHARE;
            if (teamTooPhysical && champion.damage() == DamageType.AP) {
                score += BALANCES_DAMAGE;
                reasons.add(new Reason(Kind.POSITIVE, "Equilibra o dano: seu time está muito AD"));
            } else if (teamTooMagic && champion.damage() == DamageType.AD) {
                score += BALANCES_DAMAGE;
                reasons.add(new Reason(Kind.POSITIVE, "Equilibra o dano: seu time está muito AP"));
            } else if (teamTooPhysical && champion.damage() == DamageType.AD) {
                score -= SKEWS_DAMAGE;
                reasons.add(new Reason(Kind.NEGATIVE, "Deixa o time ainda mais AD"));
            } else if (teamTooMagic && champion.damage() == DamageType.AP) {
                score -= SKEWS_DAMAGE;
                reasons.add(new Reason(Kind.NEGATIVE, "Deixa o time ainda mais AP"));
            }
        }
        if (team.maxEngage() < 2 && champion.engage() >= 2) {
            score += ADDS_ENGAGE;
            reasons.add(new Reason(Kind.POSITIVE, "Adiciona iniciação, que falta ao time"));
        }
        if (team.totalCc() < 3 && champion.cc() >= 2) {
            score += ADDS_CC;
            reasons.add(new Reason(Kind.POSITIVE, "Adiciona controle de grupo"));
        }
        return new Suggestion(entry, score, reasons);
    }
}

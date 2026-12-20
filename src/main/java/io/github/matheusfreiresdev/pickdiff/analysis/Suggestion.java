package io.github.matheusfreiresdev.pickdiff.analysis;

import io.github.matheusfreiresdev.pickdiff.pool.PoolEntry;
import java.util.List;

/**
 * Uma sugestão de pick com as justificativas (H6). Nunca "pegue X": sempre
 * opções com o porquê, como pedem as políticas da Riot (docs/pesquisa-riot.md).
 */
public record Suggestion(PoolEntry entry, int score, List<Reason> reasons) {

    public Suggestion {
        reasons = List.copyOf(reasons);
    }

    public record Reason(Kind kind, String text) {
    }

    /** Positivo (+), negativo (−) ou aviso (!): o símbolo vai junto da cor na tela. */
    public enum Kind { POSITIVE, NEGATIVE, WARNING }
}

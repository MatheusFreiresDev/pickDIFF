package io.github.matheusfreiresdev.pickdiff.champion;

import java.text.Normalizer;
import java.util.Locale;
import java.util.function.Predicate;

/**
 * Regras de busca do seletor de campeões.
 *
 * <p>A busca é tolerante: ignora maiúsculas, acentos, espaços e pontuação.
 * Assim "chogath" acha "Cho'Gath" e "drmundo" acha "Dr. Mundo".
 */
public final class ChampionSearch {

    private ChampionSearch() {
        // só métodos estáticos
    }

    /** Campeões cujo nome (pt_BR) ou id contém o texto digitado. Texto vazio aceita todos. */
    public static Predicate<Champion> byText(String query) {
        String wanted = normalize(query);
        return champion -> normalize(champion.name()).contains(wanted)
                || normalize(champion.id()).contains(wanted); // "bard" acha "Bardo" pelo id
    }

    /** Campeões que têm a classe pedida. */
    public static Predicate<Champion> byClass(ChampionClass championClass) {
        return champion -> champion.classes().contains(championClass);
    }

    /** "Cho'Gath" → "chogath", "Múmia" → "mumia". */
    static String normalize(String text) {
        // NFD separa a letra do acento ("ú" vira "u" + "´"); \p{M} remove os acentos soltos
        String withoutAccents = Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return withoutAccents.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }
}

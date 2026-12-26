package io.github.matheusfreiresdev.pickdiff.champion;

import java.util.Set;

/**
 * Um campeão do catálogo (Data Dragon).
 *
 * @param id        identificador estável ("Chogath"). Use este para salvar dados e montar URLs.
 * @param key       número do campeão (31 no Cho'Gath). É assim que as partidas da Riot
 *                  API identificam o campeão ({@code championId})
 * @param name      nome de exibição em pt_BR ("Cho'Gath"). Só para mostrar na tela.
 * @param title     título em pt_BR ("o Terror do Vazio")
 * @param classes   classes do campeão (1 ou 2)
 * @param imageFile nome do arquivo do ícone ("Chogath.png")
 */
public record Champion(String id, int key, String name, String title, Set<ChampionClass> classes, String imageFile) {

    public Champion {
        classes = Set.copyOf(classes); // cópia imutável: ninguém altera o record por fora
    }
}

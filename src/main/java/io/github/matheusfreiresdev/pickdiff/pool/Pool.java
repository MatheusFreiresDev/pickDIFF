package io.github.matheusfreiresdev.pickdiff.pool;

import io.github.matheusfreiresdev.pickdiff.champion.Lane;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A pool do jogador e as regras dela (docs/mvp.md, H2).
 *
 * <p>Guarda os campeões na ordem em que foram adicionados. A interface não
 * consegue quebrar as regras: tentar repetir um campeão ou editar um que não
 * existe lança exceção.
 */
public class Pool {

    /** championId → entrada. LinkedHashMap mantém a ordem de inclusão. */
    private final Map<String, PoolEntry> entries = new LinkedHashMap<>();

    public Pool() {
    }

    /** Cria a pool já com campeões (usado ao ler do disco). */
    public Pool(Collection<PoolEntry> initialEntries) {
        initialEntries.forEach(this::add);
    }

    public void add(PoolEntry entry) {
        if (contains(entry.championId())) {
            throw new IllegalArgumentException(entry.championId() + " já está na pool");
        }
        entries.put(entry.championId(), entry);
    }

    /** Troca rota e domínio de um campeão que já está na pool, sem mudar a posição dele. */
    public void update(PoolEntry entry) {
        if (!contains(entry.championId())) {
            throw new IllegalArgumentException(entry.championId() + " não está na pool");
        }
        entries.put(entry.championId(), entry);
    }

    /** @return false se o campeão não estava na pool */
    public boolean remove(String championId) {
        return entries.remove(championId) != null;
    }

    public boolean contains(String championId) {
        return entries.containsKey(championId);
    }

    public Optional<PoolEntry> find(String championId) {
        return Optional.ofNullable(entries.get(championId));
    }

    public List<PoolEntry> entries() {
        return List.copyOf(entries.values());
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    public int size() {
        return entries.size();
    }

    /**
     * Campeões agrupados pela rota principal, na ordem das rotas (Topo → Suporte).
     * Todas as rotas aparecem, mesmo vazias: a tela mostra "Nenhum campeão nesta rota".
     */
    public Map<Lane, List<PoolEntry>> byMainLane() {
        Map<Lane, List<PoolEntry>> groups = new EnumMap<>(Lane.class);
        for (Lane lane : Lane.values()) {
            groups.put(lane, new ArrayList<>());
        }
        for (PoolEntry entry : entries.values()) {
            groups.get(entry.mainLane()).add(entry);
        }
        groups.replaceAll((lane, list) -> List.copyOf(list)); // ninguém altera os grupos por fora
        return groups;
    }
}

package io.github.matheusfreiresdev.pickdiff.champion;

/**
 * De onde vêm os arquivos do Data Dragon.
 *
 * <p>Existe por um motivo só: nos testes, trocamos a internet por uma fonte
 * falsa e conseguimos simular "sem conexão" ou "versão nova" sem depender da rede.
 */
public interface DataDragonSource {

    /** Conteúdo do realms/br.json. */
    String fetchRealm();

    /** Conteúdo do champion.json da versão pedida. */
    String fetchChampions(String version);

    /** Bytes do ícone de um campeão ("Nocturne.png"). */
    byte[] fetchIcon(String version, String imageFile);
}

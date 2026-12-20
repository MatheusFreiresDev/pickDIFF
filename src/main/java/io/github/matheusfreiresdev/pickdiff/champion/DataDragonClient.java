package io.github.matheusfreiresdev.pickdiff.champion;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Baixa os arquivos do Data Dragon. Só faz a requisição: quem interpreta o
 * conteúdo é o {@link ChampionJsonParser}.
 *
 * <p>Endereços conferidos na documentação oficial (docs/pesquisa-riot.md).
 * Os métodos bloqueiam até a resposta chegar: nunca chame na thread da interface.
 */
public class DataDragonClient implements DataDragonSource {

    private static final String BASE_URL = "https://ddragon.leagueoflegends.com";
    private static final String LANGUAGE = "pt_BR";
    private static final Duration TIMEOUT = Duration.ofSeconds(15);

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(TIMEOUT)
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    /** realms/br.json: informa a versão usada no servidor brasileiro. */
    @Override
    public String fetchRealm() {
        return get(BASE_URL + "/realms/br.json");
    }

    /** champion.json da versão pedida, em pt_BR. */
    @Override
    public String fetchChampions(String version) {
        return get(BASE_URL + "/cdn/" + version + "/data/" + LANGUAGE + "/champion.json");
    }

    /** Endereço do ícone de um campeão (o download fica com o JavaFX, na 4.3). */
    public static String iconUrl(String version, Champion champion) {
        return BASE_URL + "/cdn/" + version + "/img/champion/" + champion.imageFile();
    }

    private String get(String url) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(TIMEOUT).GET().build();
        try {
            // UTF-8 explícito: os nomes têm acentos ("Poço de Sangue")
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                throw new DataDragonException("Data Dragon respondeu " + response.statusCode() + " para " + url);
            }
            return response.body();
        } catch (IOException e) {
            throw new DataDragonException("Sem conexão com o Data Dragon: " + url, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt(); // devolve o aviso de interrupção para quem chamou
            throw new DataDragonException("Download interrompido: " + url, e);
        }
    }
}

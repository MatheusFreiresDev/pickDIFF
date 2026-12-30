package io.github.matheusfreiresdev.pickdiff.history;

import io.github.matheusfreiresdev.pickdiff.history.RiotApiException.Reason;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;

/**
 * Cliente da Riot API: só os três endpoints documentados de que o PickDiff precisa.
 *
 * <ul>
 *   <li>account-v1 {@code /riot/account/v1/accounts/by-riot-id/{gameName}/{tagLine}}: Riot ID → PUUID</li>
 *   <li>match-v5 {@code /lol/match/v5/matches/by-puuid/{puuid}/ids}: ids das últimas partidas</li>
 *   <li>match-v5 {@code /lol/match/v5/matches/{matchId}}: detalhes de uma partida</li>
 * </ul>
 *
 * <p>A chave vem da variável de ambiente {@value #KEY_VARIABLE}, nunca do código:
 * assim ela não vai para o GitHub nem para o pacote. Ela viaja no cabeçalho
 * {@code X-Riot-Token}, e nunca na URL, para não aparecer em mensagens de erro.
 *
 * <p>Os métodos bloqueiam até a resposta chegar: nunca chame na thread da interface.
 */
public class RiotApiClient implements RiotSource {

    public static final String KEY_VARIABLE = "PICKDIFF_RIOT_KEY";

    /** Contas e partidas do servidor BR ficam no roteamento regional "americas". */
    private static final String REGIONAL_URL = "https://americas.api.riotgames.com";
    /** Ligas ficam no roteamento da plataforma: br1 é o servidor brasileiro. */
    private static final String PLATFORM_URL = "https://br1.api.riotgames.com";
    private static final Duration TIMEOUT = Duration.ofSeconds(15);

    /** ~16 chamadas por segundo, abaixo do limite da chave pessoal (20 por segundo). */
    private static final long MIN_INTERVAL_MS = 60;
    /** Quantas vezes esperar e tentar de novo quando a Riot responde 429. */
    private static final int MAX_RETRIES = 2;
    private static final long DEFAULT_RETRY_SECONDS = 10;
    /** O limite maior da chave pessoal é de 2 minutos; nunca esperar mais que isso. */
    private static final long MAX_RETRY_SECONDS = 120;

    private final String apiKey;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
    private long lastRequestAt;

    RiotApiClient(String apiKey) {
        this.apiKey = apiKey;
    }

    /** Cliente com a chave do ambiente; vazio se a variável não existir (ex.: no PC de um amigo). */
    public static Optional<RiotApiClient> fromEnvironment() {
        String key = System.getenv(KEY_VARIABLE);
        return key == null || key.isBlank() ? Optional.empty() : Optional.of(new RiotApiClient(key.strip()));
    }

    @Override
    public String accountByRiotId(RiotId riotId) {
        return get(REGIONAL_URL + "/riot/account/v1/accounts/by-riot-id/"
                + encode(riotId.gameName()) + "/" + encode(riotId.tagLine()));
    }

    /** {@code type=ranked} traz solo/duo e flex juntas; normais e ARAM ficam de fora. */
    @Override
    public String rankedMatchIds(String puuid, int count) {
        return get(REGIONAL_URL + "/lol/match/v5/matches/by-puuid/" + encode(puuid)
                + "/ids?type=ranked&start=0&count=" + count);
    }

    @Override
    public String match(String matchId) {
        return get(REGIONAL_URL + "/lol/match/v5/matches/" + encode(matchId));
    }

    @Override
    public String challengerLeague() {
        return get(PLATFORM_URL + "/lol/league/v4/challengerleagues/by-queue/RANKED_SOLO_5x5");
    }

    /** URLEncoder troca espaço por "+", que serve para formulários; num caminho de URL o certo é %20. */
    private static String encode(String part) {
        return URLEncoder.encode(part, StandardCharsets.UTF_8).replace("+", "%20");
    }

    // synchronized: o controle de ritmo só funciona se as chamadas passarem uma de cada vez
    private synchronized String get(String url) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(TIMEOUT)
                .header("X-Riot-Token", apiKey)
                .GET()
                .build();
        String endpoint = URI.create(url).getPath(); // para as mensagens: sem chave e sem parâmetros
        try {
            for (int attempt = 0; ; attempt++) {
                waitForNextSlot();
                HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                int status = response.statusCode();
                if (status == 200) {
                    return response.body();
                }
                if (status == 429 && attempt < MAX_RETRIES) {
                    // A Riot diz quantos segundos esperar no cabeçalho Retry-After
                    long seconds = response.headers().firstValue("Retry-After")
                            .map(RiotApiClient::parseSeconds).orElse(DEFAULT_RETRY_SECONDS);
                    Thread.sleep(Math.min(seconds, MAX_RETRY_SECONDS) * 1000);
                    continue;
                }
                // Decide só pelo código: a documentação avisa que o corpo do erro pode mudar
                throw new RiotApiException(reasonFor(status), "Riot API respondeu " + status + " para " + endpoint);
            }
        } catch (IOException e) {
            throw new RiotApiException(Reason.NETWORK, "Sem conexão com a Riot API: " + endpoint, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RiotApiException(Reason.NETWORK, "Chamada interrompida: " + endpoint, e);
        }
    }

    static Reason reasonFor(int status) {
        return switch (status) {
            case 401, 403 -> Reason.INVALID_KEY;
            case 404 -> Reason.NOT_FOUND;
            case 429 -> Reason.RATE_LIMITED;
            default -> Reason.SERVER;
        };
    }

    private static long parseSeconds(String value) {
        try {
            return Long.parseLong(value.strip());
        } catch (NumberFormatException e) {
            return DEFAULT_RETRY_SECONDS;
        }
    }

    /** Garante um intervalo mínimo entre duas chamadas. */
    private void waitForNextSlot() throws InterruptedException {
        long wait = lastRequestAt + MIN_INTERVAL_MS - System.currentTimeMillis();
        if (wait > 0) {
            Thread.sleep(wait);
        }
        lastRequestAt = System.currentTimeMillis();
    }
}

package io.github.matheusfreiresdev.pickdiff.client;

import java.io.IOException;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.util.Base64;
import java.util.Optional;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLEngine;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509ExtendedTrustManager;

/**
 * Conversa com o cliente do League no próprio PC (LCU), só para LER.
 *
 * <p>Usa um único endpoint, conferido no {@code /help} do próprio cliente:
 * {@code GET /lol-champ-select/v1/session} (função GetLolChampSelectV1Session).
 * Nenhum endpoint que muda algo no cliente (escolher, banir, travar) é usado.
 *
 * <p>⚠️ A LCU não é suportada pela Riot para terceiros (docs/pesquisa-riot.md, 3.1).
 */
public class LeagueClientApi {

    static final String SESSION_PATH = "/lol-champ-select/v1/session";
    private static final Duration TIMEOUT = Duration.ofSeconds(3);

    private final HttpClient http;

    public LeagueClientApi() {
        this.http = HttpClient.newBuilder().sslContext(localClientSsl()).connectTimeout(TIMEOUT).build();
    }

    /**
     * JSON da seleção de campeões atual. Vazio quando não há seleção acontecendo
     * (o cliente responde 404).
     *
     * @throws IOException se o cliente não responder (fechado ou reiniciando)
     */
    public Optional<String> champSelectSession(Lockfile lockfile) throws IOException, InterruptedException {
        String credentials = Base64.getEncoder()
                .encodeToString(("riot:" + lockfile.password()).getBytes(StandardCharsets.UTF_8));
        // Só 127.0.0.1: a conexão nunca sai do computador
        HttpRequest request = HttpRequest.newBuilder(URI.create("https://127.0.0.1:" + lockfile.port() + SESSION_PATH))
                .timeout(TIMEOUT)
                .header("Authorization", "Basic " + credentials)
                .header("Accept", "application/json")
                .GET()
                .build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() == 200) {
            return Optional.of(response.body());
        }
        if (response.statusCode() == 404) {
            return Optional.empty();
        }
        throw new IOException("O cliente respondeu " + response.statusCode());
    }

    /**
     * O cliente usa um certificado próprio, que o Java não reconhece. Este
     * contexto aceita o certificado, e ele só é usado por este HttpClient, que
     * só conecta em 127.0.0.1. Nenhuma outra conexão do app é afetada.
     */
    private static SSLContext localClientSsl() {
        TrustManager acceptLocalClient = new X509ExtendedTrustManager() {
            @Override
            public void checkClientTrusted(X509Certificate[] chain, String authType) {
            }

            @Override
            public void checkServerTrusted(X509Certificate[] chain, String authType) {
            }

            @Override
            public void checkClientTrusted(X509Certificate[] chain, String authType, Socket socket) {
            }

            @Override
            public void checkServerTrusted(X509Certificate[] chain, String authType, Socket socket) {
            }

            @Override
            public void checkClientTrusted(X509Certificate[] chain, String authType, SSLEngine engine) {
            }

            @Override
            public void checkServerTrusted(X509Certificate[] chain, String authType, SSLEngine engine) {
            }

            @Override
            public X509Certificate[] getAcceptedIssuers() {
                return new X509Certificate[0];
            }
        };
        try {
            SSLContext context = SSLContext.getInstance("TLS");
            context.init(null, new TrustManager[] {acceptLocalClient}, null);
            return context;
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Não foi possível preparar a conexão com o cliente", e);
        }
    }
}

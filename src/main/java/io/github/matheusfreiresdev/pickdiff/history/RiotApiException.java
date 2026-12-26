package io.github.matheusfreiresdev.pickdiff.history;

/**
 * Erro ao falar com a Riot API, já com o motivo que a tela precisa explicar.
 * A mensagem nunca contém a chave.
 */
public class RiotApiException extends RuntimeException {

    public enum Reason {
        /** 401/403: chave ausente, inválida ou expirada (a de desenvolvimento expira em 24 h). */
        INVALID_KEY("A chave da Riot foi recusada. Se for a de desenvolvimento, ela expira em 24 h: gere outra no portal."),
        /** 404: Riot ID inexistente. */
        NOT_FOUND("Riot ID não encontrado. Confira o nome e a tag (Nome#TAG)."),
        /** 429 mesmo depois de esperar: limite de chamadas da chave. */
        RATE_LIMITED("Limite de chamadas da Riot atingido. Espere 2 minutos e tente de novo."),
        NETWORK("Sem conexão com a Riot API. Verifique sua internet."),
        SERVER("A Riot API está com problemas agora. Tente de novo mais tarde."),
        /** Resposta 200 num formato que o PickDiff não esperava. */
        UNEXPECTED_FORMAT("A Riot API respondeu num formato inesperado.");

        private final String userMessage;

        Reason(String userMessage) {
            this.userMessage = userMessage;
        }

        public String userMessage() {
            return userMessage;
        }
    }

    private final Reason reason;

    public RiotApiException(Reason reason, String detail) {
        super(detail);
        this.reason = reason;
    }

    public RiotApiException(Reason reason, String detail, Throwable cause) {
        super(detail, cause);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}

package io.github.matheusfreiresdev.pickdiff.champion;

/** Falha ao obter ou interpretar dados do Data Dragon. */
public class DataDragonException extends RuntimeException {

    public DataDragonException(String message) {
        super(message);
    }

    public DataDragonException(String message, Throwable cause) {
        super(message, cause);
    }
}

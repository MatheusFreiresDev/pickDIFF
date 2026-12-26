package io.github.matheusfreiresdev.pickdiff.client;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/**
 * O arquivo {@code lockfile} que o cliente do League cria na pasta de instalação
 * enquanto está aberto: {@code nome:pid:porta:senha:protocolo}. Ele diz em qual
 * porta local o cliente responde e com qual senha.
 *
 * <p>⚠️ Não é documentado pela Riot (docs/pesquisa-riot.md, seção 3.1): o formato
 * foi conferido no cliente instalado. A senha nunca é mostrada nem gravada.
 */
public record Lockfile(int port, String password) {

    /** Instalação padrão, usada se o processo do cliente não for encontrado. */
    static final Path DEFAULT_DIRECTORY = Path.of("C:\\Riot Games\\League of Legends");

    public static Optional<Lockfile> parse(String content) {
        String[] parts = content.strip().split(":");
        if (parts.length != 5 || !"https".equals(parts[4])) {
            return Optional.empty();
        }
        try {
            return Optional.of(new Lockfile(Integer.parseInt(parts[2]), parts[3]));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    /** Lê o lockfile do cliente aberto; vazio se o cliente estiver fechado. */
    public static Optional<Lockfile> find() {
        Path file = clientDirectory().resolve("lockfile");
        try {
            return Files.exists(file) ? parse(Files.readString(file, StandardCharsets.UTF_8)) : Optional.empty();
        } catch (IOException e) {
            return Optional.empty(); // o cliente pode estar criando ou apagando o arquivo agora
        }
    }

    /** A pasta vem do processo LeagueClientUx.exe aberto, para achar instalações fora do C:. */
    private static Path clientDirectory() {
        return ProcessHandle.allProcesses()
                .map(process -> process.info().command().orElse(""))
                .filter(command -> command.toLowerCase().endsWith("\\leagueclientux.exe"))
                .map(command -> Path.of(command).getParent())
                .findFirst()
                .orElse(DEFAULT_DIRECTORY);
    }

    /** Sem a senha: evita que ela vaze num log ou numa mensagem de erro. */
    @Override
    public String toString() {
        return "Lockfile[port=" + port + "]";
    }
}

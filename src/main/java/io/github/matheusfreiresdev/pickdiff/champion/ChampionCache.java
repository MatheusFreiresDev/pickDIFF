package io.github.matheusfreiresdev.pickdiff.champion;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Guarda o champion.json no disco para o app funcionar sem internet.
 *
 * <p>Estrutura: {@code <raiz>/<versão>/champion.json}. Só a versão mais recente
 * fica guardada: ao salvar uma nova, as antigas são apagadas.
 */
public class ChampionCache {

    private static final String FILE_NAME = "champion.json";

    private final Path root;

    public ChampionCache(Path root) {
        this.root = root;
    }

    /** O JSON salvo e a versão dele, se houver. */
    public Optional<CachedChampions> load() {
        try (Stream<Path> dirs = listVersionDirs()) {
            // Normalmente só existe uma pasta; se sobrou outra, fica a mais nova
            Optional<Path> newest = dirs
                    .filter(dir -> Files.isRegularFile(dir.resolve(FILE_NAME)))
                    .max(Comparator.comparing(ChampionCache::lastModified));
            if (newest.isEmpty()) {
                return Optional.empty();
            }
            Path dir = newest.get();
            String json = Files.readString(dir.resolve(FILE_NAME), StandardCharsets.UTF_8);
            return Optional.of(new CachedChampions(dir.getFileName().toString(), json));
        } catch (IOException e) {
            return Optional.empty(); // cache ilegível conta como cache ausente
        }
    }

    /** Salva o JSON de uma versão e apaga as versões antigas. */
    public void save(String version, String json) {
        try {
            writeAtomically(root.resolve(version).resolve(FILE_NAME), json.getBytes(StandardCharsets.UTF_8));
            deleteVersionsOtherThan(version);
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível salvar o cache em " + root, e);
        }
    }

    /** Ícone já salvo desta versão, se existir. */
    public Optional<Path> findIcon(String version, String imageFile) {
        Path icon = iconPath(version, imageFile);
        return Files.isRegularFile(icon) ? Optional.of(icon) : Optional.empty();
    }

    /** Salva um ícone e devolve onde ele ficou. */
    public Path saveIcon(String version, String imageFile, byte[] png) {
        Path icon = iconPath(version, imageFile);
        try {
            writeAtomically(icon, png);
            return icon;
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível salvar o ícone " + icon, e);
        }
    }

    private Path iconPath(String version, String imageFile) {
        // Os ícones ficam dentro da pasta da versão: somem junto quando ela for apagada
        return root.resolve(version).resolve("img").resolve(imageFile);
    }

    /**
     * Escreve num arquivo temporário e só depois renomeia: se o app fechar
     * no meio da escrita, o arquivo antigo continua inteiro.
     */
    private static void writeAtomically(Path target, byte[] content) throws IOException {
        Files.createDirectories(target.getParent());
        Path temp = target.resolveSibling(target.getFileName() + ".tmp");
        Files.write(temp, content);
        Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    private void deleteVersionsOtherThan(String version) throws IOException {
        List<Path> old;
        try (Stream<Path> dirs = listVersionDirs()) {
            old = dirs.filter(dir -> !dir.getFileName().toString().equals(version)).toList();
        }
        for (Path dir : old) {
            deleteRecursively(dir);
        }
    }

    private Stream<Path> listVersionDirs() throws IOException {
        if (!Files.isDirectory(root)) {
            return Stream.empty();
        }
        return Files.list(root).filter(Files::isDirectory);
    }

    private static void deleteRecursively(Path dir) throws IOException {
        try (Stream<Path> paths = Files.walk(dir)) {
            // Ordem inversa: apaga os arquivos antes das pastas que os contêm
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(path);
            }
        }
    }

    private static long lastModified(Path dir) {
        try {
            return Files.getLastModifiedTime(dir.resolve(FILE_NAME)).toMillis();
        } catch (IOException e) {
            return 0;
        }
    }

    /** Conteúdo salvo no cache. */
    public record CachedChampions(String version, String json) {
    }
}

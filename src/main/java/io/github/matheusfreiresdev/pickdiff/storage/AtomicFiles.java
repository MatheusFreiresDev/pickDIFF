package io.github.matheusfreiresdev.pickdiff.storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Escrita de arquivos que nunca deixa um arquivo pela metade. */
public final class AtomicFiles {

    private AtomicFiles() {
        // só métodos estáticos
    }

    /**
     * Escreve num arquivo temporário e só depois renomeia. Se o app fechar
     * (ou o PC desligar) no meio da escrita, o arquivo antigo continua inteiro.
     */
    public static void write(Path target, byte[] content) throws IOException {
        Files.createDirectories(target.getParent());
        Path temp = target.resolveSibling(target.getFileName() + ".tmp");
        Files.write(temp, content);
        Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }
}

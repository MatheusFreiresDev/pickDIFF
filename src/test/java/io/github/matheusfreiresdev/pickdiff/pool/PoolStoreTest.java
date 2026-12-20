package io.github.matheusfreiresdev.pickdiff.pool;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.matheusfreiresdev.pickdiff.champion.Lane;
import io.github.matheusfreiresdev.pickdiff.pool.PoolStore.LoadResult;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PoolStoreTest {

    private static final PoolEntry SEJUANI = new PoolEntry("Sejuani", Lane.JUNGLE, Optional.of(Lane.TOP), Mastery.MAIN);
    private static final PoolEntry ANNIE = PoolEntry.of("Annie", Lane.MID, Mastery.LEARNING);
    private static final PoolEntry CHOGATH = new PoolEntry("Chogath", Lane.TOP, Optional.of(Lane.MID), Mastery.COMFORTABLE);

    @TempDir
    Path dir;

    private Path file;
    private PoolStore store;

    @BeforeEach
    void setUp() {
        file = dir.resolve("PickDiff").resolve("pool.json"); // pasta ainda não existe
        store = new PoolStore(file);
    }

    @Test
    @DisplayName("primeira execução: pool vazia, sem aviso")
    void emptyOnFirstRun() {
        LoadResult result = store.load();

        assertTrue(result.pool().isEmpty());
        assertTrue(result.backup().isEmpty());
    }

    @Test
    @DisplayName("o que foi salvo volta igual, na mesma ordem")
    void roundTrip() {
        store.save(new Pool(List.of(SEJUANI, ANNIE, CHOGATH)));

        assertEquals(List.of(SEJUANI, ANNIE, CHOGATH), store.load().pool().entries());
    }

    @Test
    @DisplayName("salvar de novo substitui o arquivo e não deixa temporário")
    void saveReplacesFile() throws IOException {
        store.save(new Pool(List.of(SEJUANI, ANNIE)));
        store.save(new Pool(List.of(ANNIE)));

        assertEquals(List.of(ANNIE), store.load().pool().entries());
        try (Stream<Path> files = Files.list(file.getParent())) {
            assertEquals(List.of(file), files.toList());
        }
    }

    @Test
    @DisplayName("o arquivo grava o nome da constante, não o texto da tela")
    void writesEnumNames() throws IOException {
        store.save(new Pool(List.of(SEJUANI)));
        String json = Files.readString(file, StandardCharsets.UTF_8);

        assertTrue(json.contains("\"JUNGLE\""));
        assertFalse(json.contains("Caçador"));
        assertTrue(json.contains("\"format\" : 1"));
    }

    @Test
    @DisplayName("JSON quebrado: guarda uma cópia e começa vazia")
    void backsUpBrokenJson() throws IOException {
        assertBackedUp("{ isto não é json");
    }

    @Test
    @DisplayName("formato desconhecido: guarda uma cópia")
    void backsUpUnknownFormat() throws IOException {
        assertBackedUp("""
                {"format": 2, "champions": []}
                """);
    }

    @Test
    @DisplayName("rota inválida: guarda uma cópia")
    void backsUpInvalidLane() throws IOException {
        assertBackedUp("""
                {"format": 1, "champions": [{"id": "Vi", "mainLane": "Selva", "mastery": "MAIN"}]}
                """);
    }

    @Test
    @DisplayName("secundária igual à principal (editado à mão): guarda uma cópia")
    void backsUpBrokenRule() throws IOException {
        assertBackedUp("""
                {"format": 1, "champions": [{"id": "Vi", "mainLane": "JUNGLE", "secondaryLane": "JUNGLE", "mastery": "MAIN"}]}
                """);
    }

    @Test
    @DisplayName("campeão repetido no arquivo: guarda uma cópia")
    void backsUpDuplicate() throws IOException {
        assertBackedUp("""
                {"format": 1, "champions": [
                  {"id": "Vi", "mainLane": "JUNGLE", "mastery": "MAIN"},
                  {"id": "Vi", "mainLane": "TOP", "mastery": "MAIN"}]}
                """);
    }

    /** O arquivo ruim não é apagado: vira uma cópia com o mesmo conteúdo. */
    private void assertBackedUp(String content) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8);

        LoadResult result = store.load();

        assertTrue(result.pool().isEmpty());
        Path backup = result.backup().orElseThrow();
        assertTrue(backup.getFileName().toString().startsWith("pool.json.ilegivel-"));
        assertEquals(content, Files.readString(backup, StandardCharsets.UTF_8));
        assertFalse(Files.exists(file));
    }
}

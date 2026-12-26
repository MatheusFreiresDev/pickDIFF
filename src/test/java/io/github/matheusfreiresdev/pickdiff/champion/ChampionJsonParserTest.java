package io.github.matheusfreiresdev.pickdiff.champion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ChampionJsonParserTest {

    /** Recorte real do champion.json 16.24.1 (pt_BR) com 5 campeões. */
    private static String sampleJson;

    private final ChampionJsonParser parser = new ChampionJsonParser();

    @BeforeAll
    static void loadSample() throws IOException {
        try (InputStream in = ChampionJsonParserTest.class.getResourceAsStream("champion-sample.json")) {
            sampleJson = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    @DisplayName("lê todos os campeões do arquivo")
    void readsAllChampions() {
        assertEquals(5, parser.parseChampions(sampleJson).size());
    }

    @Test
    @DisplayName("lê o número do campeão, que as partidas usam")
    void readsChampionKey() {
        assertEquals(31, find(parser.parseChampions(sampleJson), "Chogath").key());
    }

    @Test
    @DisplayName("separa id (para salvar) do nome de exibição (para mostrar)")
    void keepsIdAndDisplayNameApart() {
        Champion chogath = find(parser.parseChampions(sampleJson), "Chogath");

        assertEquals("Cho'Gath", chogath.name());
        assertEquals("Chogath.png", chogath.imageFile());
    }

    @Test
    @DisplayName("usa o nome em pt_BR (Bard vira Bardo)")
    void usesPortugueseName() {
        assertEquals("Bardo", find(parser.parseChampions(sampleJson), "Bard").name());
    }

    @Test
    @DisplayName("mantém os acentos do título")
    void keepsAccents() {
        assertEquals("a Múmia Triste", find(parser.parseChampions(sampleJson), "Amumu").title());
    }

    @Test
    @DisplayName("converte as tags em classes")
    void convertsTagsToClasses() {
        Champion nocturne = find(parser.parseChampions(sampleJson), "Nocturne");

        assertEquals(Set.of(ChampionClass.FIGHTER, ChampionClass.ASSASSIN), nocturne.classes());
    }

    @Test
    @DisplayName("ordena pelo nome de exibição")
    void sortsByDisplayName() {
        List<String> names = parser.parseChampions(sampleJson).stream().map(Champion::name).toList();

        assertEquals(List.of("Aatrox", "Amumu", "Bardo", "Cho'Gath", "Nocturne"), names);
    }

    @Test
    @DisplayName("ignora uma tag que ainda não conhecemos, sem quebrar")
    void ignoresUnknownTag() {
        String json = """
                {"data": {"Novo": {"id": "Novo", "key": "999", "name": "Novo", "title": "o Novo",
                  "image": {"full": "Novo.png"}, "tags": ["Mage", "Bard-like"]}}}
                """;

        assertEquals(Set.of(ChampionClass.MAGE), parser.parseChampions(json).getFirst().classes());
    }

    @Test
    @DisplayName("avisa com clareza se o formato do arquivo mudar")
    void failsClearlyWhenFieldIsMissing() {
        String json = """
                {"data": {"Novo": {"id": "Novo", "key": "999", "title": "o Novo", "image": {"full": "Novo.png"}, "tags": []}}}
                """;

        DataDragonException error = assertThrows(DataDragonException.class, () -> parser.parseChampions(json));
        assertTrue(error.getMessage().contains("\"name\""));
    }

    @Test
    @DisplayName("lê a versão de campeões do servidor BR")
    void readsRealmVersion() {
        String realm = """
                {"n": {"item": "16.24.1", "champion": "16.24.1"}, "v": "16.24.1", "l": "pt_BR"}
                """;

        assertEquals("16.24.1", parser.parseRealmChampionVersion(realm));
    }

    private static Champion find(List<Champion> champions, String id) {
        return champions.stream().filter(c -> c.id().equals(id)).findFirst().orElseThrow();
    }
}

package io.github.matheusfreiresdev.pickdiff.app;

/**
 * Destinos da navegação (docs/design/fluxos.md, seção 2).
 *
 * <p>Cada destino tem um ícone: caminho SVG numa grade de 24×24,
 * o mesmo desenhado nos mockups (docs/design/mockups.html).
 */
public enum Screen {
    DRAFT("Draft",
            "M4.5 4h4a1.5 1.5 0 0 1 1.5 1.5v13a1.5 1.5 0 0 1-1.5 1.5h-4A1.5 1.5 0 0 1 3 18.5v-13A1.5 1.5 0 0 1 4.5 4z"
            + "M15.5 4h4a1.5 1.5 0 0 1 1.5 1.5v13a1.5 1.5 0 0 1-1.5 1.5h-4a1.5 1.5 0 0 1-1.5-1.5v-13A1.5 1.5 0 0 1 15.5 4z"
            + "M5.5 8h2M5.5 12h2M16.5 8h2M16.5 12h2"),
    POOL("Pool",
            "M12 3l9 5-9 5-9-5 9-5zM3 13l9 5 9-5"),
    ABOUT("Sobre",
            "M21 12a9 9 0 1 1-18 0a9 9 0 1 1 18 0zM12 11v6M12 7.5v.5");

    private final String title;
    private final String iconPath;

    Screen(String title, String iconPath) {
        this.title = title;
        this.iconPath = iconPath;
    }

    public String title() {
        return title;
    }

    public String iconPath() {
        return iconPath;
    }
}

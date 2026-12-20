package io.github.matheusfreiresdev.pickdiff.app;

/** Destinos da navegação (docs/design/fluxos.md, seção 2). */
public enum Screen {
    DRAFT("Draft"),
    POOL("Pool"),
    ABOUT("Sobre");

    private final String title;

    Screen(String title) {
        this.title = title;
    }

    public String title() {
        return title;
    }
}

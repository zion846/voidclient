package dev.voidclient.module;

public enum Category {
    COMBAT("Combat"), RENDER("Render"), WORLD("World"), HUD("HUD"), CLIENT("Client");

    private final String title;

    Category(String title) {
        this.title = title;
    }

    public String title() {
        return title;
    }
}

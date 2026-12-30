package dev.voidclient.config;

import java.util.ArrayList;
import java.util.List;

/** One key belongs to at most one entry. The GUI entry can never be left without a key. */
public final class KeyRules {
    public static final int NONE = -1;
    /** GLFW key code range (GLFW_KEY_SPACE .. GLFW_KEY_LAST). */
    public static final int FIRST_KEY = 32;
    public static final int LAST_KEY = 348;

    private KeyRules() {
    }

    public record Result(boolean accepted, List<String> unbound) {
    }

    public static Result assign(List<? extends Configurable> entries, Configurable target, int key,
                                Configurable gui, int guiDefault) {
        if (target == gui && key == NONE) key = guiDefault;
        if (target != gui && key != NONE && key == gui.key()) return new Result(false, List.of());
        List<String> unbound = new ArrayList<>();
        if (key != NONE) {
            for (Configurable other : entries) {
                if (other != target && other.key() == key) {
                    other.setKey(NONE);
                    unbound.add(other.id());
                }
            }
        }
        target.setKey(key);
        return new Result(true, unbound);
    }

    /** Repairs a hand-edited or stale config. */
    public static void sanitize(List<? extends Configurable> entries, Configurable gui, int guiDefault) {
        if (gui.key() == NONE) gui.setKey(guiDefault);
        List<Integer> used = new ArrayList<>();
        used.add(gui.key());
        for (Configurable entry : entries) {
            if (entry == gui || entry.key() == NONE) continue;
            if (used.contains(entry.key())) entry.setKey(NONE);
            else used.add(entry.key());
        }
    }
}

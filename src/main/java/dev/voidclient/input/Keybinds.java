package dev.voidclient.input;

import dev.voidclient.config.KeyRules;
import dev.voidclient.gui.ClickGuiScreen;
import dev.voidclient.module.Module;
import dev.voidclient.module.ModuleManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;

import java.util.ArrayDeque;

/**
 * Presses are captured by the keyboard mixin and handled on the next tick. Handling them
 * inside the mixin would hand the same RSHIFT press to the screen it just opened.
 */
public final class Keybinds {
    private static final ArrayDeque<Integer> PRESSED = new ArrayDeque<>();

    private Keybinds() {
    }

    public static void press(long window, int key) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.currentScreen != null) return;
        if (window != client.getWindow().getHandle() || PRESSED.size() >= 32) return;
        PRESSED.add(key);
    }

    public static void clear() {
        PRESSED.clear();
    }

    public static void dispatch(MinecraftClient client, ModuleManager modules) {
        Integer key;
        while ((key = PRESSED.poll()) != null) {
            if (client.currentScreen != null) break;
            if (key == modules.clickGui().key()) {
                client.setScreen(new ClickGuiScreen(modules));
                break;
            }
            for (Module module : modules.all()) {
                if (module.toggleable() && module.key() == key) module.toggle();
            }
        }
        PRESSED.clear();
    }

    public static String name(int key) {
        if (key == KeyRules.NONE) return "None";
        return InputUtil.Type.KEYSYM.createFromCode(key).getLocalizedText().getString();
    }
}

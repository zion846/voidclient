package dev.voidclient.module.client;

import dev.voidclient.module.Category;
import dev.voidclient.module.Module;
import dev.voidclient.setting.ColorSetting;
import dev.voidclient.setting.NumberSetting;
import org.lwjgl.glfw.GLFW;

/** Holds the menu keybind and look. It is never toggled. */
public final class ClickGuiModule extends Module {
    public final ColorSetting accent = add(new ColorSetting("Accent", 0x8B5CF6));
    public final ColorSetting accentTwo = add(new ColorSetting("Accent 2", 0x22D3EE));
    public final NumberSetting speed = add(new NumberSetting("Animation Speed", 14, 6, 30, 1));
    public final NumberSetting dim = add(new NumberSetting("Background Dim", 0.45, 0, 0.8, 0.05));

    public ClickGuiModule() {
        super("clickgui", "ClickGUI", Category.CLIENT);
        setKey(defaultKey());
    }

    public int defaultKey() {
        return GLFW.GLFW_KEY_RIGHT_SHIFT;
    }

    @Override
    public boolean toggleable() {
        return false;
    }
}

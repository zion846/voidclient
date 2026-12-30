package dev.voidclient.config;

import dev.voidclient.setting.Setting;

import java.util.List;

/** What the config file and keybind rules need from a module. Free of Minecraft types. */
public interface Configurable {
    String id();

    boolean isEnabled();

    void setEnabled(boolean enabled);

    int key();

    void setKey(int key);

    List<Setting<?>> settings();

    /** False for entries that are only a settings holder (the ClickGUI). */
    default boolean toggleable() {
        return true;
    }
}

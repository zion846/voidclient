package dev.voidclient.module;

import dev.voidclient.VoidClient;
import dev.voidclient.config.Configurable;
import dev.voidclient.config.KeyRules;
import dev.voidclient.setting.Setting;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.List;

public abstract class Module implements Configurable {
    private final String id;
    private final String name;
    private final Category category;
    private final List<Setting<?>> settings = new ArrayList<>();
    private boolean enabled;
    private int key = KeyRules.NONE;
    Runnable changeListener = () -> {
    };

    protected Module(String id, String name, Category category) {
        this.id = id;
        this.name = name;
        this.category = category;
    }

    protected final <S extends Setting<?>> S add(S setting) {
        settings.add(setting);
        return setting;
    }

    @Override
    public final String id() {
        return id;
    }

    public final String name() {
        return name;
    }

    public final Category category() {
        return category;
    }

    @Override
    public final List<Setting<?>> settings() {
        return settings;
    }

    @Override
    public final boolean isEnabled() {
        return enabled;
    }

    @Override
    public final void setEnabled(boolean next) {
        if (next == enabled || !toggleable()) return;
        enabled = next;
        try {
            // during config load there is no player yet; implementations must tolerate that
            if (next) onEnable(MinecraftClient.getInstance());
            else onDisable(MinecraftClient.getInstance());
        } catch (RuntimeException e) {
            VoidClient.LOG.error("{} failed to {}", name, next ? "enable" : "disable", e);
            enabled = false;
        }
        changeListener.run();
    }

    public final void toggle() {
        setEnabled(!enabled);
    }

    @Override
    public final int key() {
        return key;
    }

    @Override
    public final void setKey(int next) {
        key = next;
        changeListener.run();
    }

    protected void onEnable(MinecraftClient client) {
    }

    protected void onDisable(MinecraftClient client) {
    }

    /** Only called while enabled, with a non-null player, world and interaction manager. */
    public void onTick(MinecraftClient client) {
    }

    /** Only called while enabled, inside the vanilla gizmo collector scope. */
    public void onWorldRender(MinecraftClient client, float tickProgress) {
    }

    public void onWorldChange() {
    }
}

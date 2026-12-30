package dev.voidclient.setting;

import com.google.gson.JsonElement;

import java.util.function.BooleanSupplier;

public abstract class Setting<T> {
    private final String name;
    private BooleanSupplier visible = () -> true;

    protected Setting(String name) {
        this.name = name;
    }

    public final String name() {
        return name;
    }

    public final boolean isVisible() {
        return visible.getAsBoolean();
    }

    public final void showWhen(BooleanSupplier condition) {
        this.visible = condition;
    }

    public abstract T get();

    public abstract void reset();

    public abstract JsonElement toJson();

    /** Ignores anything with the wrong type, so one bad entry never poisons the rest of the file. */
    public abstract void fromJson(JsonElement json);
}

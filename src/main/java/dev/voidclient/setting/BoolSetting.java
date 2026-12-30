package dev.voidclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class BoolSetting extends Setting<Boolean> {
    private final boolean fallback;
    private boolean value;

    public BoolSetting(String name, boolean fallback) {
        super(name);
        this.fallback = fallback;
        this.value = fallback;
    }

    @Override
    public Boolean get() {
        return value;
    }

    public boolean on() {
        return value;
    }

    public void toggle() {
        value = !value;
    }

    @Override
    public void reset() {
        value = fallback;
    }

    @Override
    public JsonElement toJson() {
        return new JsonPrimitive(value);
    }

    @Override
    public void fromJson(JsonElement json) {
        if (json.isJsonPrimitive() && json.getAsJsonPrimitive().isBoolean()) value = json.getAsBoolean();
    }
}

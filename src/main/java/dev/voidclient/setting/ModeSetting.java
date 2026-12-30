package dev.voidclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.util.List;

public final class ModeSetting extends Setting<String> {
    private final List<String> options;
    private final String fallback;
    private String value;

    public ModeSetting(String name, String fallback, String... options) {
        super(name);
        this.options = List.of(options);
        if (!this.options.contains(fallback)) throw new IllegalArgumentException(name + ": bad default");
        this.fallback = fallback;
        this.value = fallback;
    }

    public List<String> options() {
        return options;
    }

    @Override
    public String get() {
        return value;
    }

    public boolean is(String option) {
        return value.equals(option);
    }

    public void set(String option) {
        if (options.contains(option)) value = option;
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
        if (json.isJsonPrimitive() && json.getAsJsonPrimitive().isString()) set(json.getAsString());
    }
}

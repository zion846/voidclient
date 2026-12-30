package dev.voidclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.util.Locale;

public final class NumberSetting extends Setting<Double> {
    private final double fallback;
    private final double min;
    private final double max;
    private final double step;
    private double value;

    public NumberSetting(String name, double fallback, double min, double max, double step) {
        super(name);
        this.fallback = fallback;
        this.min = min;
        this.max = max;
        this.step = step;
        this.value = fallback;
    }

    @Override
    public Double get() {
        return value;
    }

    public float f() {
        return (float) value;
    }

    public int i() {
        return (int) Math.round(value);
    }

    public void set(double next) {
        if (!Double.isFinite(next)) return;
        double snapped = min + Math.round((next - min) / step) * step;
        value = Math.max(min, Math.min(max, snapped));
    }

    public double fraction() {
        return (value - min) / (max - min);
    }

    public void setFraction(double fraction) {
        set(min + (max - min) * Math.max(0.0, Math.min(1.0, fraction)));
    }

    public String display() {
        if (step >= 1.0) return Integer.toString(i());
        return String.format(Locale.ROOT, step >= 0.1 ? "%.1f" : "%.2f", value);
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
        if (json.isJsonPrimitive() && json.getAsJsonPrimitive().isNumber()) set(json.getAsDouble());
    }
}

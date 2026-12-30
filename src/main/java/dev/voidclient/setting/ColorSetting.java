package dev.voidclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.awt.Color;
import java.util.Locale;

/** RGB colour. HSB is kept separately so dragging saturation to 0 does not forget the hue. */
public final class ColorSetting extends Setting<Integer> {
    private final int fallback;
    private final float[] hsb = new float[3];

    public ColorSetting(String name, int rgb) {
        super(name);
        this.fallback = rgb & 0xFFFFFF;
        setRgb(fallback);
    }

    @Override
    public Integer get() {
        return rgb();
    }

    public int rgb() {
        return Color.HSBtoRGB(hsb[0], hsb[1], hsb[2]) & 0xFFFFFF;
    }

    /** ARGB with the given opacity 0..1. */
    public int argb(float opacity) {
        int alpha = Math.round(Math.max(0.0F, Math.min(1.0F, opacity)) * 255.0F);
        return alpha << 24 | rgb();
    }

    public void setRgb(int rgb) {
        Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, hsb);
    }

    public float component(int index) {
        return hsb[index];
    }

    public void setComponent(int index, float value) {
        float clamped = Math.max(0.0F, Math.min(1.0F, value));
        // hue 1.0 wraps to 0.0 and would snap the slider knob back to the start
        hsb[index] = index == 0 ? Math.min(clamped, 0.999F) : clamped;
    }

    @Override
    public void reset() {
        setRgb(fallback);
    }

    @Override
    public JsonElement toJson() {
        return new JsonPrimitive(String.format(Locale.ROOT, "#%06X", rgb()));
    }

    @Override
    public void fromJson(JsonElement json) {
        if (!json.isJsonPrimitive() || !json.getAsJsonPrimitive().isString()) return;
        String text = json.getAsString();
        if (text.matches("#[0-9a-fA-F]{6}")) setRgb(Integer.parseInt(text.substring(1), 16));
    }
}

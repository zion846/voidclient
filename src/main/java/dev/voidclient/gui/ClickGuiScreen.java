package dev.voidclient.gui;

import dev.voidclient.VoidClient;
import dev.voidclient.config.KeyRules;
import dev.voidclient.input.Keybinds;
import dev.voidclient.math.Anim;
import dev.voidclient.module.Category;
import dev.voidclient.module.Module;
import dev.voidclient.module.ModuleManager;
import dev.voidclient.module.client.ClickGuiModule;
import dev.voidclient.setting.BoolSetting;
import dev.voidclient.setting.ColorSetting;
import dev.voidclient.setting.ModeSetting;
import dev.voidclient.setting.NumberSetting;
import dev.voidclient.setting.Setting;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.awt.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Everything works with the left button alone (the chevron expands, dragging the list
 * scrolls), so it is usable with touch controls as well as a mouse.
 */
public final class ClickGuiScreen extends Screen {
    private static final int HEADER = 24;
    private static final int PAD = 6;
    private static final int TEXT = 0xF5F5FF;
    private static final int MUTED = 0x9090A8;
    private static final int WINDOW = 0x0E0E16;
    private static final int CARD = 0x181824;
    private static final int CARD_HOVER = 0x222232;
    private static final int TRACK = 0x2C2C3E;

    private enum Type {
        MODULE, BOOL, NUMBER, MODE, OPTION, COLOR, CHANNEL, KEY
    }

    /** y is in list coordinates, before scrolling. */
    private record Row(Type type, int y, int height, Module module, Setting<?> setting, int index) {
    }

    // remembered between openings
    private static Category category = Category.COMBAT;
    private static final Set<String> EXPANDED = new HashSet<>();

    private final ModuleManager modules;
    private final ClickGuiModule style;
    private final Map<String, Float> toggles = new HashMap<>();

    private float open;
    private boolean closing;
    private float scroll;
    private float scrollTarget;
    private long lastNanos = System.nanoTime();

    private Setting<?> openMode;
    private Setting<?> openColor;
    private Module listening;
    private Row pressed;
    private Row sliding;
    private double pressY;
    private boolean scrolling;
    private String toast = "";
    private long toastUntil;

    private int winX;
    private int winY;
    private int winW;
    private int winH;
    private int sideW;
    private int listX;
    private int listY;
    private int listW;
    private int listH;

    public ClickGuiScreen(ModuleManager modules) {
        super(Text.literal(VoidClient.NAME));
        this.modules = modules;
        this.style = modules.clickGui();
    }

    void reopen() {
        closing = false;
    }

    private void layout() {
        winW = Math.max(200, Math.min(440, width - 12));
        winH = Math.max(140, Math.min(280, height - 12));
        winX = (width - winW) / 2;
        winY = (height - winH) / 2 + Math.round((1.0F - Anim.easeOutCubic(open)) * 24.0F);
        sideW = winW < 300 ? 62 : 90;
        listX = winX + sideW + PAD;
        listY = winY + HEADER + PAD;
        listW = winW - sideW - PAD * 2;
        listH = winH - HEADER - PAD * 2;
    }

    private List<Row> rows() {
        List<Row> rows = new ArrayList<>();
        int y = 0;
        for (Module module : modules.in(category)) {
            rows.add(new Row(Type.MODULE, y, 22, module, null, 0));
            y += 22;
            if (EXPANDED.contains(module.id())) {
                for (Setting<?> setting : module.settings()) {
                    if (!setting.isVisible()) continue;
                    if (setting instanceof BoolSetting) {
                        rows.add(new Row(Type.BOOL, y, 18, module, setting, 0));
                        y += 18;
                    } else if (setting instanceof NumberSetting) {
                        rows.add(new Row(Type.NUMBER, y, 24, module, setting, 0));
                        y += 24;
                    } else if (setting instanceof ModeSetting mode) {
                        rows.add(new Row(Type.MODE, y, 18, module, setting, 0));
                        y += 18;
                        if (openMode == setting) {
                            for (int i = 0; i < mode.options().size(); i++) {
                                rows.add(new Row(Type.OPTION, y, 15, module, setting, i));
                                y += 15;
                            }
                        }
                    } else if (setting instanceof ColorSetting) {
                        rows.add(new Row(Type.COLOR, y, 18, module, setting, 0));
                        y += 18;
                        if (openColor == setting) {
                            for (int i = 0; i < 3; i++) {
                                rows.add(new Row(Type.CHANNEL, y, 16, module, setting, i));
                                y += 16;
                            }
                        }
                    }
                }
                rows.add(new Row(Type.KEY, y, 18, module, null, 0));
                y += 18;
            }
            y += 4;
        }
        return rows;
    }

    private float maxScroll(List<Row> rows) {
        if (rows.isEmpty()) return 0;
        Row last = rows.get(rows.size() - 1);
        return Math.max(0, last.y() + last.height() + 4 - listH);
    }

    private int top(Row row) {
        return listY + row.y() - Math.round(scroll);
    }

    private Row rowAt(double mouseX, double mouseY) {
        if (mouseX < listX || mouseX >= listX + listW || mouseY < listY || mouseY >= listY + listH) return null;
        for (Row row : rows()) {
            if (mouseY >= top(row) && mouseY < top(row) + row.height()) return row;
        }
        return null;
    }

    // ---- rendering ----

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // no vanilla blur: the dim layer in render() fades with the menu
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        float dt = Math.min(0.1F, (now - lastNanos) / 1.0e9F);
        lastNanos = now;
        open = Anim.approach(open, closing ? 0.0F : 1.0F, style.speed.f(), dt);
        float a = Anim.easeOutCubic(open);
        layout();

        context.fill(0, 0, width, height, Draw.alpha(0x000000, style.dim.f() * a));
        if (a < 0.05F) return;
        Draw.roundRect(context, winX - 1, winY - 1, winW + 2, winH + 2, 9, Draw.alpha(style.accent.rgb(), 0.45F * a));
        Draw.roundRect(context, winX, winY, winW, winH, 8, Draw.alpha(WINDOW, 0.97F * a));
        renderHeader(context, mouseX, mouseY, a);
        renderSidebar(context, mouseX, mouseY, a);

        List<Row> rows = rows();
        scrollTarget = Math.max(0, Math.min(maxScroll(rows), scrollTarget));
        scroll = Anim.approach(scroll, scrollTarget, 18.0F, dt);
        context.enableScissor(listX, listY, listX + listW, listY + listH);
        for (Row row : rows) {
            int y = top(row);
            if (y + row.height() < listY || y > listY + listH) continue;
            renderRow(context, row, y, mouseX, mouseY, a, dt);
        }
        context.disableScissor();

        float max = maxScroll(rows);
        if (max > 0) {
            int thumb = Math.max(16, Math.round(listH * listH / (listH + max)));
            int thumbY = listY + Math.round((listH - thumb) * Math.min(1.0F, scroll / max));
            context.fill(winX + winW - 4, thumbY, winX + winW - 2, thumbY + thumb, Draw.alpha(style.accent.rgb(), 0.8F * a));
        }
        if (System.currentTimeMillis() < toastUntil) {
            int w = textRenderer.getWidth(toast) + 12;
            int x = winX + (winW - w) / 2;
            Draw.roundRect(context, x, winY + winH - 20, w, 16, 4, Draw.alpha(0x2A2040, a));
            text(context, toast, x + 6, winY + winH - 16, TEXT, a);
        }
    }

    private void text(DrawContext context, String value, int x, int y, int rgb, float a) {
        context.drawText(textRenderer, value, x, y, Draw.alpha(rgb, a), false);
    }

    private String fit(String value, int maxWidth) {
        return textRenderer.trimToWidth(value, Math.max(0, maxWidth));
    }

    private void renderHeader(DrawContext context, int mouseX, int mouseY, float a) {
        context.fillGradient(winX + 8, winY + HEADER - 1, winX + winW - 8, winY + HEADER,
                Draw.alpha(style.accent.rgb(), a), Draw.alpha(style.accentTwo.rgb(), a));
        text(context, "VOID", winX + 10, winY + 8, style.accent.rgb(), a);
        text(context, "CLIENT", winX + 14 + textRenderer.getWidth("VOID"), winY + 8, style.accentTwo.rgb(), a);
        button(context, "Edit HUD", winX + winW - 84, winY + 4, 56, mouseX, mouseY, a);
        button(context, "X", winX + winW - 24, winY + 4, 18, mouseX, mouseY, a);
    }

    private void button(DrawContext context, String label, int x, int y, int w, int mouseX, int mouseY, float a) {
        boolean hover = inside(mouseX, mouseY, x, y, w, 16);
        Draw.roundRect(context, x, y, w, 16, 4, Draw.alpha(hover ? CARD_HOVER : CARD, a));
        text(context, label, x + (w - textRenderer.getWidth(label)) / 2, y + 4, TEXT, a);
    }

    private static boolean inside(double px, double py, int x, int y, int w, int h) {
        return px >= x && px < x + w && py >= y && py < y + h;
    }

    private int categoryStep() {
        return Math.min(24, (winH - HEADER - PAD) / Category.values().length);
    }

    private void renderSidebar(DrawContext context, int mouseX, int mouseY, float a) {
        int y = winY + HEADER + PAD;
        int step = categoryStep();
        for (Category entry : Category.values()) {
            boolean selected = entry == category;
            boolean hover = inside(mouseX, mouseY, winX + PAD, y, sideW - PAD, step - 3);
            if (selected || hover) {
                Draw.roundRect(context, winX + PAD, y, sideW - PAD, step - 3, 5,
                        Draw.alpha(selected ? CARD_HOVER : CARD, a));
            }
            if (selected) context.fill(winX + PAD, y + 4, winX + PAD + 2, y + step - 7, Draw.alpha(style.accent.rgb(), a));
            text(context, entry.title(), winX + PAD + 8, y + (step - 11) / 2, selected ? TEXT : MUTED, a);
            y += step;
        }
    }

    private void renderRow(DrawContext context, Row row, int y, int mouseX, int mouseY, float a, float dt) {
        boolean hover = inside(mouseX, mouseY, listX, y, listW, row.height())
                && mouseY >= listY && mouseY < listY + listH;
        int right = listX + listW - 4;
        if (row.type() == Type.MODULE) {
            renderModule(context, row, y, hover, a, dt);
            return;
        }
        context.fill(listX, y, listX + listW - 4, y + row.height(), Draw.alpha(hover ? 0x1C1C2A : 0x14141F, a));
        int x = listX + 8;
        switch (row.type()) {
            case BOOL -> {
                BoolSetting setting = (BoolSetting) row.setting();
                text(context, fit(setting.name(), listW - 40), x, y + 5, TEXT, a);
                Draw.roundRect(context, right - 16, y + 3, 12, 12, 3, Draw.alpha(TRACK, a));
                if (setting.on()) Draw.roundRect(context, right - 14, y + 5, 8, 8, 2, Draw.alpha(style.accent.rgb(), a));
            }
            case NUMBER -> {
                NumberSetting setting = (NumberSetting) row.setting();
                String value = setting.display();
                text(context, fit(setting.name(), listW - 60), x, y + 3, TEXT, a);
                text(context, value, right - 4 - textRenderer.getWidth(value), y + 3, MUTED, a);
                slider(context, y + 16, (float) setting.fraction(), style.accent.rgb(), a);
            }
            case MODE -> {
                ModeSetting setting = (ModeSetting) row.setting();
                String value = setting.get() + (openMode == setting ? "  ^" : "  v");
                text(context, fit(setting.name(), listW - 90), x, y + 5, TEXT, a);
                text(context, value, right - 4 - textRenderer.getWidth(value), y + 5, style.accentTwo.rgb(), a);
            }
            case OPTION -> {
                ModeSetting setting = (ModeSetting) row.setting();
                String option = setting.options().get(row.index());
                text(context, option, x + 10, y + 4, setting.is(option) ? style.accent.rgb() : MUTED, a);
            }
            case COLOR -> {
                ColorSetting setting = (ColorSetting) row.setting();
                text(context, fit(setting.name(), listW - 40), x, y + 5, TEXT, a);
                Draw.roundRect(context, right - 24, y + 3, 20, 12, 3, Draw.alpha(setting.rgb(), a));
            }
            case CHANNEL -> {
                ColorSetting setting = (ColorSetting) row.setting();
                text(context, new String[]{"Hue", "Sat", "Val"}[row.index()], x + 6, y + 4, MUTED, a);
                channel(context, setting, row.index(), y + 8, a);
            }
            case KEY -> {
                String value = listening == row.module() ? "Press a key (Del clears)" : Keybinds.name(row.module().key());
                text(context, "Keybind", x, y + 5, TEXT, a);
                String shown = fit(value, listW - 70);
                text(context, shown, right - 4 - textRenderer.getWidth(shown), y + 5,
                        listening == row.module() ? style.accent.rgb() : MUTED, a);
            }
            default -> {
            }
        }
    }

    private void renderModule(DrawContext context, Row row, int y, boolean hover, float a, float dt) {
        Module module = row.module();
        float on = Anim.approach(toggles.getOrDefault(module.id(), module.isEnabled() ? 1.0F : 0.0F),
                module.isEnabled() ? 1.0F : 0.0F, 16.0F, dt);
        toggles.put(module.id(), on);
        int w = listW - 4;
        Draw.roundRect(context, listX, y, w, row.height(), 5, Draw.alpha(hover ? CARD_HOVER : CARD, a));
        if (on > 0.01F) context.fill(listX, y + 5, listX + 2, y + row.height() - 5, Draw.alpha(style.accent.rgb(), on * a));

        int chevronX = listX + w - (module.toggleable() ? 46 : 18);
        text(context, fit(module.name(), chevronX - listX - 14), listX + 8, y + 7, TEXT, a);
        if (module.key() != KeyRules.NONE) {
            String key = Keybinds.name(module.key());
            int keyX = chevronX - 4 - textRenderer.getWidth(key);
            if (keyX > listX + 14 + textRenderer.getWidth(module.name())) text(context, key, keyX, y + 7, MUTED, a);
        }
        text(context, EXPANDED.contains(module.id()) ? "-" : "+", chevronX + 6, y + 7, MUTED, a);
        if (module.toggleable()) {
            int switchX = listX + w - 26;
            Draw.roundRect(context, switchX, y + 6, 20, 10, 5, Draw.alpha(Draw.mix(TRACK, style.accent.rgb(), on), a));
            Draw.roundRect(context, switchX + 1 + Math.round(10 * on), y + 7, 8, 8, 4, Draw.alpha(TEXT, a));
        }
    }

    private int trackX() {
        return listX + 8;
    }

    private int trackW() {
        return listW - 20;
    }

    private void slider(DrawContext context, int y, float fraction, int rgb, float a) {
        Draw.roundRect(context, trackX(), y, trackW(), 4, 2, Draw.alpha(TRACK, a));
        int filled = Math.round(trackW() * fraction);
        if (filled > 0) Draw.roundRect(context, trackX(), y, filled, 4, 2, Draw.alpha(rgb, a));
        Draw.roundRect(context, trackX() + filled - 3, y - 2, 7, 8, 3, Draw.alpha(TEXT, a));
    }

    private void channel(DrawContext context, ColorSetting setting, int index, int y, float a) {
        int start = trackX() + 30;
        int w = trackW() - 30;
        float hue = setting.component(0);
        float saturation = setting.component(1);
        float value = setting.component(2);
        for (int i = 0; i < w; i += 2) {
            float t = i / (float) w;
            int rgb = switch (index) {
                case 1 -> Color.HSBtoRGB(hue, t, value);
                case 2 -> Color.HSBtoRGB(hue, saturation, t);
                default -> Color.HSBtoRGB(t, 1.0F, 1.0F);
            };
            context.fill(start + i, y - 2, start + Math.min(w, i + 2), y + 3, Draw.alpha(rgb, a));
        }
        int knob = start + Math.round(w * setting.component(index));
        Draw.roundRect(context, knob - 2, y - 4, 5, 9, 2, Draw.alpha(TEXT, a));
    }

    // ---- input ----

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (closing) return true;
        double mx = click.x();
        double my = click.y();
        if (listening != null) {
            listening = null;
            return true;
        }
        layout();
        if (click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            if (inside(mx, my, winX + winW - 84, winY + 4, 56, 16)) {
                client.setScreen(new HudEditorScreen(this, modules));
                return true;
            }
            if (inside(mx, my, winX + winW - 24, winY + 4, 18, 16)) {
                close();
                return true;
            }
            int y = winY + HEADER + PAD;
            for (Category entry : Category.values()) {
                if (inside(mx, my, winX + PAD, y, sideW - PAD, categoryStep() - 3)) {
                    category = entry;
                    scroll = scrollTarget = 0;
                    openMode = openColor = null;
                    return true;
                }
                y += categoryStep();
            }
        }
        pressed = rowAt(mx, my);
        pressY = my;
        scrolling = false;
        sliding = null;
        if (pressed != null && click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            // only the track starts a drag, so the label half of a slider can still scroll the list
            if (pressed.type() == Type.CHANNEL || (pressed.type() == Type.NUMBER && my >= top(pressed) + 11)) {
                sliding = pressed;
                slide(mx);
            }
        }
        return true;
    }

    private void slide(double mouseX) {
        if (sliding.setting() instanceof NumberSetting number) {
            number.setFraction((mouseX - trackX()) / trackW());
        } else if (sliding.setting() instanceof ColorSetting color) {
            color.setComponent(sliding.index(), (float) ((mouseX - trackX() - 30) / (trackW() - 30)));
        }
        VoidClient.get().config().markDirty();
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (sliding != null) {
            slide(click.x());
        } else if (pressed != null || scrolling) {
            if (!scrolling && Math.abs(click.y() - pressY) > 4) scrolling = true;
            if (scrolling) {
                scrollTarget = (float) Math.max(0, Math.min(maxScroll(rows()), scrollTarget - offsetY));
                scroll = scrollTarget;
            }
        }
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (sliding == null && pressed != null && !scrolling && !closing) {
            activate(pressed, click.x(), click.button());
        }
        pressed = null;
        sliding = null;
        scrolling = false;
        return true;
    }

    private void activate(Row row, double mouseX, int button) {
        boolean secondary = button == GLFW.GLFW_MOUSE_BUTTON_RIGHT;
        if (!secondary && button != GLFW.GLFW_MOUSE_BUTTON_LEFT) return;
        Module module = row.module();
        if (row.type() == Type.MODULE) {
            boolean chevron = module.toggleable() && mouseX >= listX + listW - 50 && mouseX < listX + listW - 32;
            if (secondary || chevron || !module.toggleable()) {
                if (!EXPANDED.remove(module.id())) EXPANDED.add(module.id());
            } else {
                module.toggle();
            }
            return;
        }
        if (secondary && row.setting() != null) {
            row.setting().reset();
        } else {
            switch (row.type()) {
                case BOOL -> ((BoolSetting) row.setting()).toggle();
                case MODE -> openMode = openMode == row.setting() ? null : row.setting();
                case OPTION -> {
                    ModeSetting mode = (ModeSetting) row.setting();
                    mode.set(mode.options().get(row.index()));
                    openMode = null;
                }
                case COLOR -> openColor = openColor == row.setting() ? null : row.setting();
                case KEY -> listening = module;
                default -> {
                }
            }
        }
        VoidClient.get().config().markDirty();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        scrollTarget = (float) Math.max(0, Math.min(maxScroll(rows()), scrollTarget - vertical * 26));
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.key();
        if (listening != null) {
            if (key == GLFW.GLFW_KEY_ESCAPE) {
                listening = null;
            } else if (key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE) {
                bind(listening, KeyRules.NONE);
            } else if (key >= KeyRules.FIRST_KEY && key <= KeyRules.LAST_KEY) {
                bind(listening, key);
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE || key == style.key()) close();
        return true;
    }

    private void bind(Module module, int key) {
        KeyRules.Result result = KeyRules.assign(modules.all(), module, key, style, style.defaultKey());
        listening = null;
        if (!result.accepted()) {
            toast(Keybinds.name(key) + " opens the menu, pick another");
        } else if (!result.unbound().isEmpty()) {
            toast(Keybinds.name(key) + " moved from " + String.join(", ", result.unbound()));
        }
        VoidClient.get().config().markDirty();
    }

    private void toast(String message) {
        toast = message;
        toastUntil = System.currentTimeMillis() + 2500;
    }

    @Override
    public void close() {
        closing = true;
        listening = null;
    }

    @Override
    public void tick() {
        if (closing && open <= 0.05F) client.setScreen(null);
    }

    @Override
    public void removed() {
        VoidClient.get().config().save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}

package dev.voidclient.module.hud;

import dev.voidclient.gui.Draw;
import dev.voidclient.math.Anim;
import dev.voidclient.module.Category;
import dev.voidclient.module.Module;
import dev.voidclient.module.ModuleManager;
import dev.voidclient.setting.BoolSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ArrayListHud extends HudModule {
    private static final int LINE = 12;

    private final ModuleManager modules;
    private final BoolSetting showHud = add(new BoolSetting("Show HUD Modules", false));
    private final Map<String, Float> progress = new HashMap<>();

    public ArrayListHud(ModuleManager modules) {
        super("arraylist", "ArrayList", 99.5, 1);
        this.modules = modules;
        setEnabled(true);
    }

    private boolean listed(Module module) {
        if (module == this || module.category() == Category.CLIENT) return false;
        return showHud.on() || module.category() != Category.HUD;
    }

    /** Enabled modules plus the ones still sliding out, widest first. */
    private List<Module> rows(MinecraftClient client) {
        List<Module> rows = new ArrayList<>();
        for (Module module : modules.all()) {
            if (listed(module) && (module.isEnabled() || progress.getOrDefault(module.id(), 0.0F) > 0.02F)) {
                rows.add(module);
            }
        }
        rows.sort(Comparator.comparingInt((Module m) -> client.textRenderer.getWidth(m.name())).reversed());
        return rows;
    }

    @Override
    protected int width(MinecraftClient client, boolean preview) {
        int widest = client.textRenderer.getWidth("ArrayList");
        for (Module module : rows(client)) widest = Math.max(widest, client.textRenderer.getWidth(module.name()));
        return widest + 10;
    }

    @Override
    protected int height(MinecraftClient client, boolean preview) {
        return Math.max(1, rows(client).size()) * LINE;
    }

    @Override
    protected void draw(DrawContext context, MinecraftClient client, int width, int height,
                        float alpha, float dt, boolean preview) {
        float top = 0;
        List<Module> rows = rows(client);
        for (Module module : modules.all()) {
            if (!listed(module)) continue;
            float next = Anim.approach(progress.getOrDefault(module.id(), 0.0F),
                    module.isEnabled() ? 1.0F : 0.0F, 12.0F, dt);
            progress.put(module.id(), next);
        }
        if (preview && rows.isEmpty()) {
            context.drawText(client.textRenderer, "ArrayList", 3, 2, color.argb(1.0F), true);
            return;
        }
        boolean right = rightAligned();
        for (Module module : rows) {
            float shown = Anim.easeOutCubic(progress.getOrDefault(module.id(), 0.0F));
            int textWidth = client.textRenderer.getWidth(module.name());
            int offset = Math.round((1.0F - shown) * (textWidth + 10) * (right ? 1 : -1));
            int left = (right ? width - textWidth - 8 : 0) + offset;
            int y = Math.round(top);
            float fade = alpha * shown;
            if (background.get() > 0) {
                context.fill(left, y, left + textWidth + 8, y + LINE, Draw.alpha(0x0E0E16, background.f() * fade));
            }
            int bar = right ? left + textWidth + 6 : left;
            context.fill(bar, y, bar + 2, y + LINE, color.argb(fade));
            if (fade > 0.05F) {
                context.drawText(client.textRenderer, module.name(), left + (right ? 3 : 5), y + 2, color.argb(fade), true);
            }
            top += LINE * shown;
        }
    }
}

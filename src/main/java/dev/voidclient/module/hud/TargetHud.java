package dev.voidclient.module.hud;

import dev.voidclient.gui.Draw;
import dev.voidclient.math.Anim;
import dev.voidclient.module.combat.AuraModule;
import dev.voidclient.setting.BoolSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.EntityHitResult;

import java.util.Locale;

public final class TargetHud extends HudModule {
    private final AuraModule aura;
    private final BoolSetting crosshair = add(new BoolSetting("Use Crosshair Target", true));
    private LivingEntity shown;
    private float healthBar;

    public TargetHud(AuraModule aura) {
        super("target_hud", "Target HUD", 50, 68);
        this.aura = aura;
        setEnabled(true);
    }

    private LivingEntity current(MinecraftClient client) {
        LivingEntity target = aura.target();
        if (target != null) return target;
        if (crosshair.on() && client.crosshairTarget instanceof EntityHitResult hit
                && hit.getEntity() instanceof LivingEntity living && living.isAlive()) {
            return living;
        }
        return null;
    }

    @Override
    protected boolean hasContent(MinecraftClient client) {
        LivingEntity target = current(client);
        if (target != null) shown = target;
        return target != null;
    }

    @Override
    public void onWorldChange() {
        shown = null;
    }

    @Override
    protected int width(MinecraftClient client, boolean preview) {
        return 130;
    }

    @Override
    protected int height(MinecraftClient client, boolean preview) {
        return 40;
    }

    @Override
    protected void draw(DrawContext context, MinecraftClient client, int width, int height,
                        float alpha, float dt, boolean preview) {
        LivingEntity target = shown;
        String name = "Preview Target";
        String info = "3.0m  |  armor 10";
        float health = 14;
        float max = 20;
        if (target != null && client.player != null) {
            name = target.getName().getString();
            info = String.format(Locale.ROOT, "%.1fm  |  armor %d", client.player.distanceTo(target), target.getArmor());
            health = target.getHealth() + target.getAbsorptionAmount();
            max = Math.max(1.0F, target.getMaxHealth());
        }
        float fraction = Math.max(0.0F, Math.min(1.0F, health / max));
        healthBar = Anim.approach(healthBar, fraction, 10.0F, dt);

        panel(context, width, height, alpha);
        int text = Draw.alpha(0xF5F5FF, alpha);
        context.drawText(client.textRenderer, client.textRenderer.trimToWidth(name, width - 40), 7, 6, text, true);
        String hp = String.format(Locale.ROOT, "%.1f", health);
        context.drawText(client.textRenderer, hp, width - 7 - client.textRenderer.getWidth(hp), 6, color.argb(alpha), true);
        context.drawText(client.textRenderer, info, 7, 18, Draw.alpha(0xA0A0B8, alpha), false);
        Draw.roundRect(context, 7, 30, width - 14, 4, 2, Draw.alpha(0x2A2A3A, alpha));
        int filled = Math.round((width - 14) * healthBar);
        if (filled > 0) Draw.roundRect(context, 7, 30, filled, 4, 2, color.argb(alpha));
    }
}

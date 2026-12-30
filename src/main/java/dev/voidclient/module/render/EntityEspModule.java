package dev.voidclient.module.render;

import dev.voidclient.game.EntityFilter;
import dev.voidclient.module.Category;
import dev.voidclient.module.Module;
import dev.voidclient.setting.BoolSetting;
import dev.voidclient.setting.ColorSetting;
import dev.voidclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public final class EntityEspModule extends Module {
    private final BoolSetting players = add(new BoolSetting("Players", true));
    private final BoolSetting hostiles = add(new BoolSetting("Hostiles", true));
    private final BoolSetting passives = add(new BoolSetting("Passives", false));
    private final BoolSetting invisibles = add(new BoolSetting("Invisibles", true));
    private final NumberSetting range = add(new NumberSetting("Range", 128, 8, 512, 8));
    private final BoolSetting fill = add(new BoolSetting("Filled", true));
    private final NumberSetting opacity = add(new NumberSetting("Fill Opacity", 0.25, 0.05, 1, 0.05));
    private final BoolSetting outline = add(new BoolSetting("Outline", true));
    private final NumberSetting lineWidth = add(new NumberSetting("Line Width", 1.5, 0.5, 5, 0.5));
    private final ColorSetting playerColor = add(new ColorSetting("Player Color", 0x8B5CF6));
    private final ColorSetting hostileColor = add(new ColorSetting("Hostile Color", 0xFF4D6D));
    private final ColorSetting passiveColor = add(new ColorSetting("Passive Color", 0x4ADE80));
    private final NumberSetting maxBoxes = add(new NumberSetting("Max Boxes", 200, 16, 512, 8));

    private final EntityFilter filter = new EntityFilter(players, hostiles, passives, invisibles);

    public EntityEspModule() {
        super("entity_esp", "Entity ESP", Category.RENDER);
        opacity.showWhen(fill::on);
        lineWidth.showWhen(outline::on);
    }

    @Override
    public void onWorldRender(MinecraftClient client, float tickProgress) {
        double maxSquared = range.get() * range.get();
        int drawn = 0;
        for (Entity entity : client.world.getEntities()) {
            if (drawn >= maxBoxes.i()) break;
            EntityFilter.Kind kind = filter.match(entity, client.player);
            if (kind == null || client.player.squaredDistanceTo(entity) > maxSquared) continue;
            ColorSetting color = switch (kind) {
                case PLAYER -> playerColor;
                case HOSTILE -> hostileColor;
                case PASSIVE -> passiveColor;
            };
            Vec3d lerped = entity.getLerpedPos(tickProgress);
            Box box = entity.getBoundingBox().offset(
                    lerped.x - entity.getX(), lerped.y - entity.getY(), lerped.z - entity.getZ());
            Boxes.draw(box, color, fill.on() ? opacity.f() : 0.0F, outline.on() ? lineWidth.f() : 0.0F);
            drawn++;
        }
    }
}

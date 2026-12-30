package dev.voidclient.module;

import dev.voidclient.VoidClient;
import dev.voidclient.game.ActionLock;
import dev.voidclient.module.client.ClickGuiModule;
import dev.voidclient.module.combat.AuraModule;
import dev.voidclient.module.hud.ArrayListHud;
import dev.voidclient.module.hud.FpsHud;
import dev.voidclient.module.hud.HudManager;
import dev.voidclient.module.hud.PingHud;
import dev.voidclient.module.hud.TargetHud;
import dev.voidclient.module.hud.WatermarkHud;
import dev.voidclient.module.render.BedEspModule;
import dev.voidclient.module.render.EntityEspModule;
import dev.voidclient.module.world.BedBreakerModule;
import dev.voidclient.module.world.ScaffoldModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public final class ModuleManager {
    private final List<Module> modules = new ArrayList<>();
    private final ClickGuiModule clickGui = new ClickGuiModule();
    private final AuraModule aura = new AuraModule();
    private final BedEspModule bedEsp = new BedEspModule();
    private final BedBreakerModule bedBreaker = new BedBreakerModule();
    private final ScaffoldModule scaffold = new ScaffoldModule();
    private final HudManager hud;

    public ModuleManager() {
        // tick order is action priority: whoever claims the ActionLock first acts
        modules.add(scaffold);
        modules.add(bedBreaker);
        modules.add(aura);
        modules.add(new EntityEspModule());
        modules.add(bedEsp);
        modules.add(new ArrayListHud(this));
        modules.add(new WatermarkHud());
        modules.add(new TargetHud(aura));
        modules.add(new FpsHud());
        modules.add(new PingHud());
        modules.add(clickGui);
        hud = new HudManager(this);
    }

    public List<Module> all() {
        return modules;
    }

    public List<Module> in(Category category) {
        return modules.stream().filter(m -> m.category() == category).toList();
    }

    public ClickGuiModule clickGui() {
        return clickGui;
    }

    public ScaffoldModule scaffold() {
        return scaffold;
    }

    public HudManager hud() {
        return hud;
    }

    public void onChange(Runnable listener) {
        for (Module module : modules) module.changeListener = listener;
    }

    public boolean needsBeds() {
        return bedEsp.isEnabled() || bedBreaker.isEnabled();
    }

    public int bedScanRadius() {
        int radius = bedEsp.isEnabled() ? bedEsp.range() : 0;
        return bedBreaker.isEnabled() ? Math.max(radius, 16) : radius;
    }

    public void tick(MinecraftClient client) {
        ActionLock.reset();
        for (Module module : modules) {
            if (module.isEnabled()) safely(module, () -> module.onTick(client));
        }
    }

    /** A broken module switches itself off instead of taking the game down with it. */
    public void safely(Module module, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException | LinkageError e) {
            VoidClient.LOG.error("{} crashed and was disabled", module.name(), e);
            module.setEnabled(false);
            MinecraftClient.getInstance().inGameHud.setOverlayMessage(
                    Text.literal(module.name() + " disabled after an error, see latest.log"), false);
        }
    }
}

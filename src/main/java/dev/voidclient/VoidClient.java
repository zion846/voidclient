package dev.voidclient;

import dev.voidclient.config.ConfigManager;
import dev.voidclient.config.KeyRules;
import dev.voidclient.game.BedTracker;
import dev.voidclient.game.BlockMiner;
import dev.voidclient.input.Keybinds;
import dev.voidclient.module.Module;
import dev.voidclient.module.ModuleManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class VoidClient implements ClientModInitializer {
    public static final String NAME = "Void Client";
    public static final String VERSION = "1.0.0";
    public static final Logger LOG = LoggerFactory.getLogger("voidclient");

    private static VoidClient instance;

    private ModuleManager modules;
    private ConfigManager config;
    private ClientWorld lastWorld;
    private int ticks;

    public static VoidClient get() {
        return instance;
    }

    public ModuleManager modules() {
        return modules;
    }

    public ConfigManager config() {
        return config;
    }

    @Override
    public void onInitializeClient() {
        instance = this;
        modules = new ModuleManager();
        config = new ConfigManager(FabricLoader.getInstance().getConfigDir().resolve("voidclient.json"),
                modules.all(), LOG::warn);
        config.load();
        KeyRules.sanitize(modules.all(), modules.clickGui(), modules.clickGui().defaultKey());
        modules.onChange(config::markDirty);

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(context -> renderWorld());
        HudElementRegistry.addLast(Identifier.of("voidclient", "hud"),
                (context, tickCounter) -> modules.hud().render(context));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(this::resetWorldState));
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> config.save());
    }

    private void tick(MinecraftClient client) {
        if (client.world != lastWorld) {
            lastWorld = client.world;
            resetWorldState();
        }
        if (client.player == null || client.world == null || client.interactionManager == null) {
            Keybinds.clear();
            return;
        }
        Keybinds.dispatch(client, modules);
        if (modules.needsBeds()) BedTracker.tick(client, modules.bedScanRadius());
        modules.tick(client);
        // debounced so dragging a slider does not write the file every tick
        if (++ticks % 40 == 0 && client.currentScreen == null) config.saveIfDirty();
    }

    private void renderWorld() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return;
        float tickProgress = client.getRenderTickCounter().getTickProgress(false);
        for (Module module : modules.all()) {
            if (module.isEnabled()) modules.safely(module, () -> module.onWorldRender(client, tickProgress));
        }
    }

    private void resetWorldState() {
        BlockMiner.forget();
        BedTracker.clear();
        for (Module module : modules.all()) module.onWorldChange();
    }
}

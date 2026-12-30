package dev.voidclient.mixin;

import dev.voidclient.game.BlockMiner;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
    @Inject(method = "handleBlockBreaking", at = @At("HEAD"), cancellable = true)
    private void voidclient$keepModuleMining(boolean breaking, CallbackInfo ci) {
        // the player's own attack key always wins
        if (!breaking && BlockMiner.isActive()) ci.cancel();
    }
}

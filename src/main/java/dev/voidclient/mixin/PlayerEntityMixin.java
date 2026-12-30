package dev.voidclient.mixin;

import dev.voidclient.VoidClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin {
    @Inject(method = "clipAtLedge", at = @At("HEAD"), cancellable = true)
    private void voidclient$safeWalk(CallbackInfoReturnable<Boolean> cir) {
        VoidClient client = VoidClient.get();
        if (client != null && (Object) this == MinecraftClient.getInstance().player
                && client.modules().scaffold().safeWalking()) {
            cir.setReturnValue(true);
        }
    }
}

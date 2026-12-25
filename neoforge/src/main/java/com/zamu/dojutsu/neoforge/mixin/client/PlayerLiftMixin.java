package com.zamu.dojutsu.neoforge.mixin.client;

import com.zamu.dojutsu.client.render.AttachedVisualRenderer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Quien lanza el Shinra Tensei grande se ve algo elevado (DJT-501). Igual en los dos loaders. */
@Mixin(PlayerRenderer.class)
public abstract class PlayerLiftMixin {

    @Inject(method = "getRenderOffset(Lnet/minecraft/client/player/AbstractClientPlayer;F)Lnet/minecraft/world/phys/Vec3;",
            at = @At("RETURN"), cancellable = true)
    private void dojutsu$lift(AbstractClientPlayer player, float partialTick, CallbackInfoReturnable<Vec3> cir) {
        cir.setReturnValue(AttachedVisualRenderer.lift(player, partialTick, cir.getReturnValue()));
    }
}

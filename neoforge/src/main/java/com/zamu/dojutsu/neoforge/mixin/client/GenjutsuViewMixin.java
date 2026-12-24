package com.zamu.dojutsu.neoforge.mixin.client;

import com.zamu.dojutsu.client.render.VictimView;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Pinta lo que ve la victima de un genjutsu antes de la mano, la mano despues, y nunca la interfaz (DJT-390). Uno igual en cada loader. */
@Mixin(GameRenderer.class)
public abstract class GenjutsuViewMixin {

    @Inject(method = "renderLevel", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/renderer/LightTexture;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V"))
    private void dojutsu$world(DeltaTracker delta, CallbackInfo info) {
        VictimView.paint((GameRenderer) (Object) this, delta, false);
    }

    @Inject(method = "renderLevel", at = @At("TAIL"))
    private void dojutsu$hand(DeltaTracker delta, CallbackInfo info) {
        VictimView.paint((GameRenderer) (Object) this, delta, true);
    }
}

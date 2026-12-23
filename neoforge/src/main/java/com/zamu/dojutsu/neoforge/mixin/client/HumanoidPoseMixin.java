package com.zamu.dojutsu.neoforge.mixin.client;

import com.zamu.dojutsu.client.render.AttachedVisualRenderer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** El brazo quieto de quien sostiene un jutsu grande (F11/DJT-309). Igual en los dos loaders. */
@Mixin(HumanoidModel.class)
public abstract class HumanoidPoseMixin {

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void dojutsu$poseArm(LivingEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
            float netHeadYaw, float headPitch, CallbackInfo ci) {
        AttachedVisualRenderer.poseArm(entity, (HumanoidModel<?>) (Object) this);
    }
}

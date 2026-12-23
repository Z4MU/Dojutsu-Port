package com.zamu.dojutsu.neoforge.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zamu.dojutsu.client.render.AttachedVisualRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** En tercera persona, esconde el objeto de la mano que lleva un jutsu (F11/DJT-309). Igual en los dos loaders. */
@Mixin(ItemInHandLayer.class)
public abstract class HeldItemLayerMixin {

    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void dojutsu$hideItem(LivingEntity holder, ItemStack stack, ItemDisplayContext context, HumanoidArm arm,
            PoseStack poseStack, MultiBufferSource buffers, int packedLight, CallbackInfo ci) {
        if (AttachedVisualRenderer.hidesItem(holder, arm)) {
            ci.cancel();
        }
    }
}

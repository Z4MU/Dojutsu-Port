package com.zamu.dojutsu.fabric.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.zamu.dojutsu.client.render.AttachedVisualRenderer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * El Chidori en la propia mano, en primera persona (F11/DJT-249). fabric-api no tiene evento para dibujar en la mano;
 * NeoForge si ({@code RenderHandEvent}), y se dispara en este mismo punto.
 */
@Mixin(ItemInHandRenderer.class)
public abstract class HandRendererMixin {

    @Inject(method = "renderArmWithItem", at = @At("HEAD"))
    private void dojutsu$renderAttachedVisual(AbstractClientPlayer player, float partialTick, float pitch,
            InteractionHand hand, float swingProgress, ItemStack stack, float equipProgress, PoseStack poseStack,
            MultiBufferSource buffers, int packedLight, CallbackInfo ci) {
        AttachedVisualRenderer.renderFirstPerson(hand, equipProgress, partialTick, poseStack, buffers);
    }

    /** Con un jutsu en la mano, se dibuja como si estuviera vacia: el brazo, sin el objeto (F11/DJT-309). */
    @ModifyVariable(method = "renderArmWithItem", at = @At("HEAD"), argsOnly = true)
    private ItemStack dojutsu$hideItem(ItemStack stack, @Local(argsOnly = true) AbstractClientPlayer player,
            @Local(argsOnly = true) InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND && AttachedVisualRenderer.hidesItem(player, player.getMainArm())
                ? ItemStack.EMPTY : stack;
    }
}

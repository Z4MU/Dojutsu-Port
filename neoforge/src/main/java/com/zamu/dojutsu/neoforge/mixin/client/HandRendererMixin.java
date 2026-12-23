package com.zamu.dojutsu.neoforge.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import com.zamu.dojutsu.client.render.AttachedVisualRenderer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Esconde en primera persona el objeto de la mano que lleva un jutsu. Cancelar {@code RenderHandEvent} no sirve: quitaria
 * tambien el brazo.
 */
@Mixin(ItemInHandRenderer.class)
public abstract class HandRendererMixin {

    /** Con un jutsu en la mano, se dibuja como si estuviera vacia: el brazo, sin el objeto (F11/DJT-309). */
    @ModifyVariable(method = "renderArmWithItem", at = @At("HEAD"), argsOnly = true)
    private ItemStack dojutsu$hideItem(ItemStack stack, @Local(argsOnly = true) AbstractClientPlayer player,
            @Local(argsOnly = true) InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND && AttachedVisualRenderer.hidesItem(player, player.getMainArm())
                ? ItemStack.EMPTY : stack;
    }
}

package com.zamu.dojutsu.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.zamu.dojutsu.world.BlackFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lo que le falta al fuego negro para portarse como el normal (DJT-374): su lista de cosas que arden es la del fuego de
 * Minecraft, con lo que le anadan otros mods, y el fuego que nace de el tambien es negro. El fuego normal no cambia. Hay
 * uno igual en cada loader.
 */
@Mixin(FireBlock.class)
public abstract class FireBlockMixin {

    @Shadow
    private int getIgniteOdds(BlockState state) {
        throw new AssertionError();
    }

    @Shadow
    private int getBurnOdds(BlockState state) {
        throw new AssertionError();
    }

    @Inject(method = "getIgniteOdds(Lnet/minecraft/world/level/block/state/BlockState;)I", at = @At("HEAD"), cancellable = true)
    private void dojutsu$igniteLikeFire(BlockState state, CallbackInfoReturnable<Integer> cir) {
        if (dojutsu$isBlack()) {
            cir.setReturnValue(((FireBlockMixin) (Object) (Block) Blocks.FIRE).getIgniteOdds(state));
        }
    }

    @Inject(method = "getBurnOdds(Lnet/minecraft/world/level/block/state/BlockState;)I", at = @At("HEAD"), cancellable = true)
    private void dojutsu$burnLikeFire(BlockState state, CallbackInfoReturnable<Integer> cir) {
        if (dojutsu$isBlack()) {
            cir.setReturnValue(((FireBlockMixin) (Object) (Block) Blocks.FIRE).getBurnOdds(state));
        }
    }

    @ModifyReturnValue(method = "getStateWithAge", at = @At("RETURN"))
    private BlockState dojutsu$spreadBlack(BlockState spread) {
        return dojutsu$isBlack() ? BlackFireBlock.blacken(spread) : spread;
    }

    private boolean dojutsu$isBlack() {
        return (Object) this instanceof BlackFireBlock;
    }
}

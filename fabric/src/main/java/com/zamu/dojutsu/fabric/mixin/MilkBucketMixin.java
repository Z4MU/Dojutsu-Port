package com.zamu.dojutsu.fabric.mixin;

import com.zamu.dojutsu.registry.ModEffects;
import java.util.List;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.MilkBucketItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** La leche quita todos los estados menos Tsukuyomi (DJT-392). En NeoForge lo hace un evento suyo. */
@Mixin(MilkBucketItem.class)
public abstract class MilkBucketMixin {

    @Redirect(method = "finishUsingItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;removeAllEffects()Z"))
    private boolean dojutsu$allButTsukuyomi(LivingEntity drinker) {
        boolean removed = false;
        for (MobEffectInstance state : List.copyOf(drinker.getActiveEffects())) {
            if (!state.is(ModEffects.tsukuyomi())) {
                removed |= drinker.removeEffect(state.getEffect());
            }
        }
        return removed;
    }
}

package com.zamu.dojutsu.neoforge.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.zamu.dojutsu.dojutsu.ability.BlackFlameService;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Quien arde con la llama negra no se cura con la comida (DJT-373): para el, y solo para el, es como si la regla
 * {@code naturalRegeneration} estuviera apagada. El juego tampoco le cobra entonces el hambre de esa curacion. Pociones,
 * manzanas doradas y jutsus no pasan por aqui. Hay uno igual en cada loader.
 */
@Mixin(FoodData.class)
public abstract class FoodDataMixin {

    @ModifyExpressionValue(method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private boolean dojutsu$noHealingWhileBurning(boolean healsNaturally, Player player) {
        return healsNaturally && !BlackFlameService.isBurning(player);
    }
}

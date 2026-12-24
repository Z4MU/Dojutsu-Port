package com.zamu.dojutsu.jutsu;

import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.LivingEntity;

/**
 * {@code "needsGround": true} en {@code effectParams} (F11/DJT-332): la tecnica solo sale con los pies en el suelo, el
 * {@code no_ground} del datapack. Vale para cualquier familia y no cobra chakra.
 */
final class GroundRule {

    private GroundRule() {
    }

    static boolean isBroken(LivingEntity caster, JutsuEntry entry) {
        return !caster.onGround() && entry.effectParams().isJsonObject()
                && GsonHelper.getAsBoolean(entry.effectParams().getAsJsonObject(), "needsGround", false);
    }
}

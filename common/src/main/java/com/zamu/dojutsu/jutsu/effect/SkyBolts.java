package com.zamu.dojutsu.jutsu.effect;

import com.google.gson.JsonObject;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;

/**
 * Rayos que caen del cielo sobre un objetivo (F11/DJT-304). Los pide cada tecnica con {@code "skyBolts"}, y <b>no</b>
 * salen por ser de rayo: en el datapack solo los invocan {@code lightning_bolt} (uno) y {@code kirin} (cinco). El Chidori
 * y el Raikiri son golpes, y al dar solo saltan chispas.
 */
final class SkyBolts {

    private SkyBolts() {
    }

    /** Cuantos rayos declara la tecnica sobre cada objetivo; 0 si no dice nada. */
    static int count(JsonObject effectParams) {
        return Math.max(0, GsonHelper.getAsInt(effectParams, "skyBolts", 0));
    }

    /** Solo se ven y se oyen: el dano lo pone cada tecnica en su JSON. */
    static void strike(ServerLevel level, LivingEntity target, int count, LivingEntity caster) {
        for (int i = 0; i < count; i++) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
            if (bolt == null) {
                return;
            }
            bolt.moveTo(target.position());
            bolt.setVisualOnly(true);
            bolt.setCause(caster instanceof ServerPlayer player ? player : null);
            level.addFreshEntity(bolt);
        }
    }
}

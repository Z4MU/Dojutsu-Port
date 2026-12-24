package com.zamu.dojutsu.jutsu.effect;

import com.google.gson.JsonObject;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Rayos que caen del cielo sobre un objetivo (F11/DJT-304). Los pide cada tecnica con {@code "skyBolts"}, y <b>no</b>
 * salen por ser de rayo: en el datapack solo los invocan {@code lightning_bolt} (uno) y {@code kirin} (cinco). El Chidori
 * y el Raikiri son golpes, y al dar solo saltan chispas.
 */
final class SkyBolts {

    /** Bloques hacia arriba: mas de lo que Minecraft dibuja un rayo con cualquier ajuste. */
    private static final double OUT_OF_SIGHT = 400.0D;

    private SkyBolts() {
    }

    /** Cuantos rayos declara la tecnica sobre cada objetivo; 0 si no dice nada. */
    static int count(JsonObject effectParams) {
        return Math.max(0, GsonHelper.getAsInt(effectParams, "skyBolts", 0));
    }

    /** Solo se ven y se oyen: el dano lo pone cada tecnica en su JSON. */
    static void strike(ServerLevel level, LivingEntity target, int count, LivingEntity caster) {
        strikeAt(level, target.position(), count, caster);
    }

    /**
     * El trueno y el destello del cielo, sin el rayo a la vista (DJT-339): dentro de la columna del Kirin parecia una barra
     * gris. Los dos los pone la propia entidad en cada cliente, asi que cae tan arriba que no se dibuja.
     */
    static void strikeUnseen(ServerLevel level, LivingEntity target, int count, LivingEntity caster) {
        if (count <= 0) {
            return;
        }
        strikeAt(level, target.position().add(0.0D, OUT_OF_SIGHT, 0.0D), count, caster);
        level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.LIGHTNING_BOLT_IMPACT,
                SoundSource.WEATHER, 2.0F, 0.5F + level.random.nextFloat() * 0.2F);
    }

    private static void strikeAt(ServerLevel level, Vec3 at, int count, LivingEntity caster) {
        for (int i = 0; i < count; i++) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
            if (bolt == null) {
                return;
            }
            bolt.moveTo(at);
            bolt.setVisualOnly(true);
            bolt.setCause(caster instanceof ServerPlayer player ? player : null);
            level.addFreshEntity(bolt);
        }
    }
}

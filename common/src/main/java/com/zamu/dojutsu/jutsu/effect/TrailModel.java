package com.zamu.dojutsu.jutsu.effect;

import com.google.gson.JsonObject;
import com.zamu.dojutsu.entity.JutsuVisual;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Lo que brota en cada casilla de un {@link BlockTrail} y se rompe al acabar (DJT-409): los picos de Frozen Waste. El modelo mira
 * hacia donde va el rastro.
 *
 * <p>{@code "trailModel"}: {@code frames} (los de brotar, del entero al mas bajo, uno por tick; def. 1) · {@code variants} (cuantos
 * juegos de esos hay, que se alternan; def. 1) · {@code scale} (la del modelo; def. 1) · {@code breakFrames} (los que van detras, con los trozos; def. 0) · {@code nearSize}
 * (su tamano junto a quien lanza, para no taparle la vista; def. 1) · {@code fullAt} (a cuantos bloques lo tiene entero; def. 1) ·
 * {@code meltTicks} (con {@code dojutsu:frozen_waste} de bloque, lo que tardan en derretirse; def. 0, nunca).
 */
record TrailModel(float scale, int frames, int variants, int breakFrames, float nearSize, float fullAt, int meltTicks) {

    /** Lo que siguen en pie con los bloques ya puestos: el cliente tarda en dibujarlos, y los ultimos acaban de brotar. */
    static final int HOLD_TICKS = 4;

    private static final int BREAK_FRAME_TICKS = 2;
    /** Bloques de alto del modelo entero. */
    private static final float HEIGHT = 2.0F;
    /** Tamano con el que no sobresale de su bloque. */
    private static final float ONE_BLOCK_WIDE = 0.55F;
    /** Los trozos de un grupo pequeno, a su tamano, no saldrian del bloque. */
    private static final float MIN_SHARDS = 0.8F;
    private static final float TURN = 9.0F;

    static Optional<TrailModel> parse(JsonObject params) {
        if (!params.has("trailModel")) {
            return Optional.empty();
        }
        JsonObject json = GsonHelper.getAsJsonObject(params, "trailModel");
        return Optional.of(new TrailModel(GsonHelper.getAsFloat(json, "scale", 1.0F), Math.max(1, GsonHelper.getAsInt(json, "frames", 1)),
                Math.max(1, GsonHelper.getAsInt(json, "variants", 1)), Math.max(0, GsonHelper.getAsInt(json, "breakFrames", 0)),
                GsonHelper.getAsFloat(json, "nearSize", 1.0F), GsonHelper.getAsFloat(json, "fullAt", 1.0F),
                Math.max(0, GsonHelper.getAsInt(json, "meltTicks", 0))));
    }

    /**
     * @param distance    bloques hasta quien lanza
     * @param room        bloques libres hacia arriba
     * @param wideGround  si a los dos lados hay suelo en que apoyarse
     */
    float size(double distance, int room, boolean wideGround) {
        float grown = fullAt <= 1.0F ? 1.0F : Mth.clamp((float) (distance - 1.0D) / (fullAt - 1.0F), 0.0F, 1.0F);
        float size = Math.min(Mth.lerp(grown, nearSize, 1.0F), room / HEIGHT);
        return wideGround ? size : Math.min(size, ONE_BLOCK_WIDE);
    }

    int firstFrame(int order) {
        return order % variants * frames;
    }

    /** Un poco girados a un lado y a otro, para que no parezcan el mismo repetido. */
    static float yaw(Vec3 way, int order) {
        return (float) Math.toDegrees(Math.atan2(-way.x, way.z)) + (order % 2 == 0 ? -TURN : TURN);
    }

    JutsuVisual sprout(ServerLevel level, String jutsuId, BlockPos cell, float size, float yaw, int order, int lifetime) {
        JutsuVisual visual = CellModel.standing(level, jutsuId, cell, scale * size, yaw, firstFrame(order), frames, 1, lifetime);
        visual.playBackwards();
        visual.show();
        return visual;
    }

    void shatter(ServerLevel level, String jutsuId, BlockPos cell, float size, float yaw) {
        if (breakFrames > 0) {
            CellModel.standing(level, jutsuId, cell, scale * Math.max(size, MIN_SHARDS), yaw, variants * frames, breakFrames, BREAK_FRAME_TICKS,
                    breakFrames * BREAK_FRAME_TICKS).show();
        }
    }
}

package com.zamu.dojutsu.jutsu.effect;

import com.zamu.dojutsu.data.NinjaData;
import com.zamu.dojutsu.jutsu.JutsuEntry;
import com.zamu.dojutsu.jutsu.PlayerCastContext;
import java.util.OptionalInt;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * La afinidad de quien lanza con la naturaleza de la tecnica (F11/DJT-331). En el datapack no solo es un requisito: tambien
 * decide hasta donde llega ({@code internal/wind_check} y compania) o cuanto mide el muro.
 */
final class CasterAffinity {

    /**
     * El datapack usa 400, pero su afinidad se queda en 500 (solo una trampa la pone en 2000) y nadie pasaria del segundo
     * tramo. Entre cuatro, el ultimo se alcanza (DJT-334).
     */
    private static final int STEP = 100;
    private static final int STEPS = 5;

    private CasterAffinity() {
    }

    /** Vacio si quien lanza no es un jugador o la tecnica no pide afinidad. */
    static OptionalInt of(ServerLevel level, LivingEntity caster, JutsuEntry jutsu) {
        if (!(caster instanceof ServerPlayer player)) {
            return OptionalInt.empty();
        }
        return jutsu.definition().affinityRequirement()
                .map(need -> OptionalInt.of(new PlayerCastContext(NinjaData.get(player), level.getGameTime())
                        .affinity(need.natureId())))
                .orElseGet(OptionalInt::empty);
    }

    /** Duracion segun la afinidad: un quinto por cada 100, entera desde 400. Con 100 ticks, los 20/40/60/80/100 del datapack. */
    static int scaledTicks(int fullTicks, int affinity) {
        int step = Math.clamp(affinity / STEP + 1, 1, STEPS);
        return Math.max(1, fullTicks * step / STEPS);
    }
}

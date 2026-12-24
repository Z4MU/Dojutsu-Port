package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.dojutsu.EyeModels;
import com.zamu.dojutsu.entity.JutsuVisual;
import com.zamu.dojutsu.entity.ProjectileAnimationSpec;
import com.zamu.dojutsu.registry.ModEffects;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.LivingEntity;

/**
 * Los tres tomoe que giran sobre quien esta en un Genjutsu o en Tsukuyomi, jugador o criatura (DJT-395). Los pone el servidor
 * y los quita en cuanto se acaba el estado, muere o se va. Los ven todos, menos la victima en primera persona.
 */
public final class GenjutsuMark {

    /** Una vuelta cada 3,6 segundos en el Genjutsu y cada 7,2 en Tsukuyomi, que es como se distinguen. */
    private static final float GENJUTSU_SPIN = 5.0F;
    private static final float TSUKUYOMI_SPIN = 2.5F;
    private static final int GROW_TICKS = 6;
    private static final int FADE_TICKS = 10;

    private static final Map<UUID, JutsuVisual> MARKS = new HashMap<>();

    private GenjutsuMark() {
    }

    /** Se los pone, si no los tenia ya. */
    static void put(LivingEntity victim) {
        JutsuVisual old = MARKS.get(victim.getUUID());
        if (old != null && !old.isRemoved() && old.host() == victim) {
            return;
        }
        float spin = victim.hasEffect(ModEffects.tsukuyomi()) ? TSUKUYOMI_SPIN : GENJUTSU_SPIN;
        JutsuVisual mark = JutsuVisual.create(victim.level(), EyeModels.of("genjutsu_tomoe"), 1.0F,
                new ProjectileAnimationSpec(spin, 0.0F, 0.0F, 0.0F, 1, 1), Integer.MAX_VALUE, false, 0, 0, victim.position(), 0.0F, null);
        mark.hoverAbove(victim);
        mark.sprout(GROW_TICKS);
        mark.show();
        MARKS.put(victim.getUUID(), mark);
    }

    /** Un tick de servidor. */
    public static void tick(MinecraftServer server) {
        MARKS.values().removeIf(mark -> {
            LivingEntity victim = mark.host();
            if (mark.isRemoved() || victim == null) {
                mark.discard(); // se fue a otro mundo, se desconecto o ya no esta cargada
                return true;
            }
            if (!victim.isAlive() || !victim.hasEffect(ModEffects.genjutsu()) && !victim.hasEffect(ModEffects.tsukuyomi())) {
                mark.wither(FADE_TICKS);
                return true;
            }
            mark.setPos(victim.position());
            return false;
        });
    }

    /** Olvida todo al cerrar el mundo. */
    public static void clear() {
        MARKS.clear();
    }
}

package com.zamu.dojutsu.jutsu.effect;

import com.zamu.dojutsu.chakra.ChakraService;
import com.zamu.dojutsu.core.PlayerTickSystem;
import com.zamu.dojutsu.core.TickPhase;
import com.zamu.dojutsu.data.NinjaData;
import com.zamu.dojutsu.dojutsu.ability.TsukuyomiLock;
import com.zamu.dojutsu.jutsu.JutsuEntry;
import com.zamu.dojutsu.network.NinjaSync;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * La cura seguida de Mystical Palm (DJT-421): un lanzamiento la empieza y sigue mientras se mire a alguien a quien curar. Cada
 * pulso cobra lo mismo que el lanzamiento. Acaba al apartar la vista, sin chakra o con el paciente curado.
 *
 * <p>Desvio aprobado por el usuario: en el datapack se lanza cada 5 ticks, y cada regeneracion pisa a la anterior antes de curar.
 *
 * <p>Transitoria: no se guarda, y al morir o desconectar se olvida.
 */
public final class HealChannel {

    /** Cuanto se puede apartar la vista sin que se corte, en ticks. */
    static final int GRACE_TICKS = 10;

    /** Que toca en un tick. */
    enum Step {
        WAIT, PULSE, STOP
    }

    private static final class Running {
        private final JutsuEntry jutsu;
        private final HealEffect.Pulse pulse;
        private int age;
        private int unseen;

        private Running(JutsuEntry jutsu, HealEffect.Pulse pulse) {
            this.jutsu = jutsu;
            this.pulse = pulse;
        }
    }

    private static final Map<UUID, Running> RUNNING = new HashMap<>();

    private HealChannel() {
    }

    /**
     * Decision pura de cada tick.
     *
     * @param age    ticks desde el primer pulso, que da el lanzamiento
     * @param unseen ticks seguidos sin mirar a nadie a quien curar
     */
    static Step step(int age, int unseen, int pulseTicks) {
        if (unseen >= GRACE_TICKS) {
            return Step.STOP;
        }
        return unseen == 0 && age % pulseTicks == 0 ? Step.PULSE : Step.WAIT;
    }

    static void start(ServerPlayer caster, JutsuEntry jutsu, HealEffect.Pulse pulse) {
        RUNNING.put(caster.getUUID(), new Running(jutsu, pulse));
    }

    static boolean isRunning(ServerPlayer caster, JutsuEntry jutsu) {
        Running running = RUNNING.get(caster.getUUID());
        return running != null && running.jutsu.id().equals(jutsu.id());
    }

    /** Al desconectar. */
    public static void forget(UUID playerId) {
        RUNNING.remove(playerId);
    }

    /** Sigue las curas en marcha. Sin ninguna, es mirar un mapa vacio. */
    public static final class Tick implements PlayerTickSystem {

        @Override
        public TickPhase phase() {
            return TickPhase.JUTSU_TIMERS;
        }

        @Override
        public void tick(ServerPlayer player) {
            Running running = RUNNING.isEmpty() ? null : RUNNING.get(player.getUUID());
            if (running != null && !advance(player, running)) {
                RUNNING.remove(player.getUUID());
                HealVisuals.stop(player, running.jutsu, HealVisuals.parse(running.jutsu.effectParams().getAsJsonObject()));
            }
        }

        private static boolean advance(ServerPlayer player, Running running) {
            if (!player.isAlive() || player.isSpectator() || !TsukuyomiLock.canUseTechniques(player)) {
                return false;
            }
            HealEffect.Params params = HealEffect.Params.parse(running.jutsu.effectParams().getAsJsonObject());
            LivingEntity target = AimedTarget.of(player.serverLevel(), player, params.radius()).orElse(null);
            running.age++;
            running.unseen = target == null ? running.unseen + 1 : 0;
            Step step = step(running.age, running.unseen, running.pulse.ticks());
            if (step != Step.PULSE) {
                return step == Step.WAIT;
            }
            if (target.getHealth() >= target.getMaxHealth()
                    || !ChakraService.consume(NinjaData.get(player), running.jutsu.definition().chakraCost())) {
                return false;
            }
            HealEffect.pulse(player.serverLevel(), player, target, params, running.pulse, running.age);
            NinjaSync.sendDelta(player);
            return true;
        }
    }
}

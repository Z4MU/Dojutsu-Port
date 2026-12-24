package com.zamu.dojutsu.jutsu.effect;

import com.mojang.logging.LogUtils;
import com.zamu.dojutsu.DojutsuMod;
import com.zamu.dojutsu.core.PlayerTickSystem;
import com.zamu.dojutsu.core.TickPhase;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.slf4j.Logger;

/**
 * Golpe cargado (F4/DJT-085d, {@code [S06]}): la familia de efecto <b>{@code primed_strike}</b> del rayo
 * (lightning_bolt, chidori, lightning_cutter, drilling_hand_of_sage_lightning). Castear <b>arma</b> el golpe
 * durante una ventana; el <b>siguiente golpe cuerpo a cuerpo</b> del caster descarga el efecto (daño + un rayo
 * visual) sobre el objetivo. Reproduce {@code d.lb_ready}/{@code d.chi_ready} + {@code hit_effect} del datapack.
 *
 * <p><b>Divergencia documentada:</b> el datapack consume el chakra <b>al golpear</b>; aqui el pipeline lo consume
 * <b>al castear</b> (armar). Armar y fallar el golpe gasta el chakra — divergencia menor, coherente con el
 * "consumir en cast" del {@code JutsuCastPipeline}.
 *
 * <p><b>DJT-300.</b> Algunos ya no piden golpear: el Chidori se descarga al <b>chocar corriendo</b> y el Rasengan sale
 * con un impulso ({@link StrikeStyle}). Quien detecta el choque es un {@link ContactDetector}; que pasa al dar, un
 * {@link StrikeImpact}. El puno sigue valiendo para todos.
 *
 * <p>Estado <b>transitorio</b> (no persiste): al desconectar se olvida ({@link #forget}); la ventana caduca sola
 * (expiracion perezosa). Es infraestructura de este efecto; se registra en el arranque.
 */
public final class PrimedStrikeManager {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** Clave del visual del golpe armado en la mano (F11/DJT-249). */
    static final String VISUAL_KEY = "primed_strike";

    /**
     * Golpe armado de un caster.
     *
     * @param impact        que pasa al dar
     * @param expiresAtTick hasta que tick de mundo es valido
     * @param contact       quien vigila el choque, o vacio si hay que golpear a mano
     */
    record Primed(String jutsuId, StrikeImpact impact, long expiresAtTick, Optional<ContactDetector> contact) {

        public Primed {
            Objects.requireNonNull(jutsuId, "jutsuId");
        }

        /** Indica si el golpe sigue armado al tick dado (la ventana no expiro). */
        public boolean isLiveAt(long nowTick) {
            return nowTick < expiresAtTick;
        }
    }

    /** Golpes armados por caster (UUID -> Primed). Un cast nuevo reemplaza; se poda al golpear/expirar. */
    private static final Map<UUID, Primed> PRIMED = new ConcurrentHashMap<>();

    private PrimedStrikeManager() {
    }

    /** Suscribe el hook de golpe. Llamar una vez en el arranque. */
    public static void register() {
        EntityEvent.LIVING_HURT.register(PrimedStrikeManager::onLivingHurt);
    }

    /** Olvida el golpe armado de un jugador (al desconectar). */
    public static void forget(UUID playerId) {
        PRIMED.remove(playerId);
    }

    /** Lo pierde sin descargarlo: se apaga tambien en la mano (Tsukuyomi, DJT-391). */
    public static void disarm(ServerPlayer player) {
        if (PRIMED.remove(player.getUUID()) != null) {
            AttachedVisualService.stop(player, VISUAL_KEY);
        }
    }

    /**
     * Arma un golpe cargado para el caster durante {@code windowTicks} desde ahora. Armar otro sustituye al anterior.
     */
    static void arm(ServerPlayer caster, String jutsuId, StrikeImpact impact, StrikeStyle style, int windowTicks) {
        long expiresAt = caster.serverLevel().getGameTime() + Math.max(1, windowTicks);
        PRIMED.put(caster.getUUID(), new Primed(jutsuId, impact, expiresAt,
                style.strikesOnContact() ? Optional.of(new SweptContactDetector()) : Optional.empty()));
    }

    /**
     * Busca el choque de los golpes que se descargan por contacto (DJT-300). Solo hace algo mientras hay uno armado: el
     * resto del tiempo es mirar un mapa vacio.
     */
    public static final class ContactTick implements PlayerTickSystem {

        @Override
        public TickPhase phase() {
            return TickPhase.JUTSU_TIMERS;
        }

        @Override
        public void tick(ServerPlayer player) {
            Primed primed = PRIMED.isEmpty() ? null : live(player);
            if (primed != null) {
                primed.contact().flatMap(detector -> detector.poll(player))
                        .ifPresent(hit -> discharge(player, primed, hit.target(), hit.closingSpeed()));
            }
        }
    }

    private static EventResult onLivingHurt(LivingEntity target, DamageSource source, float amount) {
        if (source.getDirectEntity() instanceof ServerPlayer attacker && attacker != target) {
            Primed primed = live(attacker);
            if (primed != null) {
                discharge(attacker, primed, target, 0.0D); // a mano: sin carrera, el golpe minimo
            }
        }
        return EventResult.pass(); // no cancelamos el golpe normal: el del jutsu se suma
    }

    /** El golpe armado, o {@code null} si no hay o su ventana ya paso (y entonces se olvida). */
    private static Primed live(ServerPlayer attacker) {
        Primed primed = PRIMED.get(attacker.getUUID());
        if (primed != null && !primed.isLiveAt(attacker.serverLevel().getGameTime())) {
            PRIMED.remove(attacker.getUUID());
            return null;
        }
        return primed;
    }

    private static void discharge(ServerPlayer attacker, Primed primed, LivingEntity target, double closingSpeed) {
        PRIMED.remove(attacker.getUUID()); // antes de hacer dano, que vuelve a pasar por aqui: un golpe, una descarga
        AttachedVisualService.stop(attacker, VISUAL_KEY);
        primed.impact().apply(attacker, target, closingSpeed);
        LOGGER.debug("[{}] {} descargo {} sobre {} a {} bloques por tick.", DojutsuMod.MOD_NAME,
                attacker.getGameProfile().getName(), primed.jutsuId(), target.getName().getString(), closingSpeed);
    }
}

package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.bijuu.jinchuriki.FormService;
import com.zamu.dojutsu.chakra.ChakraService;
import com.zamu.dojutsu.data.NinjaData;
import com.zamu.dojutsu.data.PlayerNinjaData;
import com.zamu.dojutsu.dojutsu.EyeModels;
import com.zamu.dojutsu.dojutsu.EyeRegistry;
import com.zamu.dojutsu.entity.JutsuVisual;
import com.zamu.dojutsu.entity.NinjaProjectile;
import com.zamu.dojutsu.entity.ShellLook;
import com.zamu.dojutsu.network.NinjaSync;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Quien tiene Preta puesto y lo que se traga (DJT-504). Todo en el servidor.
 *
 * <p>Se traga lo que lleve la marca {@code absorbable}, y nada mas. El jutsu desaparece, asi que paga una sola vez: si hay dos Preta
 * cerca, al mas proximo. No se traga los propios. Se quita al acabar, morir, cambiar de dimension, desconectarse o quedarse sin
 * el ojo.
 */
public final class PretaBarrier {

    /** Hasta donde alcanza, en bloques. No se dibuja: la burbuja que se ve es pequena, para no confundirla con Shinra Tensei. */
    static final double REACH = 5.0D;
    /** Lo que da cada jutsu tragado. */
    static final int CHAKRA_PER_JUTSU = 100;
    /** Lo que roba cada golpe, como mucho. */
    static final int CHAKRA_PER_HIT = 100;

    private static final float SHELL_RADIUS = 1.4F;
    private static final int OPEN_TICKS = 6;
    private static final ShellLook LOOK = new ShellLook(0xDDF0FF, 0.45F, 0.05F, 24, 2);

    private static final class Barrier {
        private final ServerPlayer player;
        private final ServerLevel level;
        private final long until;
        private final JutsuVisual shell;
        private long lastSteal = Long.MIN_VALUE;

        private Barrier(ServerPlayer player, JutsuVisual shell) {
            this.player = player;
            this.level = player.serverLevel();
            this.until = level.getGameTime() + PretaPathAbility.DURATION_TICKS;
            this.shell = shell;
        }

        /** Sigue siendo el mismo jugador, vivo, en el mismo mundo y con el ojo encendido. */
        private boolean holds() {
            return level.getServer().getPlayerList().getPlayer(player.getUUID()) == player && player.isAlive() && player.level() == level
                    && hasEye(player);
        }
    }

    private static final Map<UUID, Barrier> ACTIVE = new HashMap<>();

    private PretaBarrier() {
    }

    /** Suscribe el robo de chakra. Llamar una vez al arrancar. */
    public static void register() {
        EntityEvent.LIVING_HURT.register((target, source, amount) -> {
            if (source.is(DamageTypes.PLAYER_ATTACK) && source.getDirectEntity() instanceof ServerPlayer attacker) {
                steal(attacker, target);
            }
            return EventResult.pass(); // el golpe duele igual
        });
    }

    /**
     * Al golpear con la mano o un arma roba chakra (DJT-505): a un jugador, hasta 100 de lo que tenga; una criatura no tiene, pero da
     * 100. A quien se golpea, y no al mas cercano como en el datapack. Una vez por tick, tambien con un golpe que barre.
     */
    private static void steal(ServerPlayer attacker, LivingEntity target) {
        Barrier barrier = ACTIVE.get(attacker.getUUID());
        if (barrier == null || !isActive(attacker) || !lands(attacker, target)) {
            return;
        }
        long now = barrier.level.getGameTime();
        if (now == barrier.lastSteal) {
            return;
        }
        int stolen = CHAKRA_PER_HIT;
        if (target instanceof ServerPlayer victim) {
            PlayerNinjaData data = NinjaData.get(victim);
            stolen = Math.min(CHAKRA_PER_HIT, data.chakra().chakra());
            if (stolen <= 0) {
                return;
            }
            ChakraService.consume(data, stolen);
            NinjaSync.sendDelta(victim);
        }
        barrier.lastSteal = now;
        gain(attacker, stolen);
        PretaFx.steal(attacker, target);
    }

    /** Si el golpe va a doler: el aviso llega tambien con los que no hacen nada, y a base de clics se robaria sin limite. */
    private static boolean lands(ServerPlayer attacker, LivingEntity target) {
        if (target == attacker || target instanceof ArmorStand || !target.isAlive() || target.invulnerableTime > 10) {
            return false;
        }
        return !(target instanceof Player player) || !player.getAbilities().invulnerable && attacker.canHarmPlayer(player);
    }

    static void raise(ServerPlayer player) {
        stop(player);
        JutsuVisual shell = JutsuVisual.create(player.level(), EyeModels.of("gravity_shell"), SHELL_RADIUS, ShinraTenseiAbility.STILL,
                PretaPathAbility.DURATION_TICKS, false, 0, 0, player.position(), 0.0F, null);
        shell.shell(LOOK);
        shell.follow(player);
        shell.sprout(OPEN_TICKS);
        shell.show();
        ACTIVE.put(player.getUUID(), new Barrier(player, shell));
    }

    /** Si lo tiene puesto y le vale ahora mismo. */
    public static boolean isActive(LivingEntity entity) {
        Barrier barrier = ACTIVE.get(entity.getUUID());
        return barrier != null && barrier.player == entity && barrier.holds();
    }

    /** Un tick de servidor. */
    public static void tick(MinecraftServer server) {
        for (Barrier barrier : new ArrayList<>(ACTIVE.values())) {
            if (!barrier.holds() || barrier.level.getGameTime() >= barrier.until) {
                stop(barrier.player);
            } else {
                barrier.shell.setPos(barrier.player.position());
            }
        }
    }

    /** Se lo quita, si lo tenia. El descanso cuenta desde ahora. */
    public static void stop(ServerPlayer player) {
        Barrier barrier = ACTIVE.remove(player.getUUID());
        if (barrier != null) {
            barrier.shell.discard();
            EyeAbilityService.rest(player, PretaPathAbility.ID, PretaPathAbility.REST_TICKS);
        }
    }

    /** Olvida todo al cerrar el mundo. */
    public static void clear() {
        ACTIVE.clear();
    }

    /** Se lo traga el Preta mas cercano que lo alcance, si lo hay. Lo llama el proyectil antes de moverse y de golpear. */
    public static boolean absorb(NinjaProjectile projectile) {
        if (ACTIVE.isEmpty()) {
            return false;
        }
        Vec3 at = projectile.getBoundingBox().getCenter();
        ServerPlayer nearest = null;
        double best = REACH * REACH;
        for (Barrier barrier : ACTIVE.values()) {
            double distance = barrier.player.getBoundingBox().getCenter().distanceToSqr(at);
            if (distance <= best && barrier.level == projectile.level() && projectile.getOwner() != barrier.player && barrier.holds()) {
                nearest = barrier.player;
                best = distance;
            }
        }
        if (nearest == null) {
            return false;
        }
        PretaFx.swallow(nearest, projectile);
        gain(nearest, CHAKRA_PER_JUTSU);
        projectile.discard();
        return true;
    }

    /** Un jutsu que no vuela y le habria dado: no le hace nada. Solo paga a uno, aunque alcance a varios. */
    public static void absorbArea(ServerPlayer player, LivingEntity caster, boolean pays) {
        PretaFx.swallowFrom(player, caster);
        if (pays) {
            gain(player, CHAKRA_PER_JUTSU);
        }
    }

    /** Chakra ganado, sin pasar del maximo, y su sonido ({@code entity.illusioner.prepare_mirror ... 1 2}). */
    private static void gain(ServerPlayer player, int amount) {
        PlayerNinjaData data = NinjaData.get(player);
        ChakraService.restore(data, amount);
        NinjaSync.sendDelta(player);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ILLUSIONER_PREPARE_MIRROR, SoundSource.MASTER,
                0.5F, 2.0F); // a 0.5 se oye a 8 bloques, como el selector del datapack
    }

    private static boolean hasEye(ServerPlayer player) {
        List<String> abilities = NinjaData.get(player).eye().poweredEye().flatMap(EyeRegistry::get).map(eye -> eye.abilities()).orElse(List.of());
        return abilities.contains(PretaPathAbility.ID) && !FormService.suppressesEyes(player.getUUID());
    }
}

package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.domain.eye.SafeLanding;
import com.zamu.dojutsu.dojutsu.ability.ChibakuReturns.Place;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Como baja quien sale de Chibaku Tensei (DJT-509). El datapack lo suelta a 20 bloques: con 12 del golpe y 17 de la caida, casi siempre
 * muere. Aqui la caida quita 6 como mucho; lo decidio el usuario. Si debajo no hay suelo firme, se le devuelve a donde lo cogieron.
 */
final class ChibakuFall {

    /** El golpe al reventar: {@code instant_damage 1 1}. */
    static final float DAMAGE = 12.0F;
    /** Con esto acumulado, y lo que cae en su ultimo tick, el golpe no pasa de 6. */
    static final float MAX_FALL = 7.4F;
    /** Mas de esto por debajo de donde estaba ya es un precipicio. */
    private static final int CLIFF = 4;
    private static final int LIMIT_TICKS = 240;
    /** El cliente tarda en enterarse de que ya no pisa suelo. */
    private static final int SETTLE_TICKS = 5;

    private record Falling(LivingEntity entity, ServerLevel level, Vec3 origin, boolean gentle, long since) {
    }

    private static final Map<UUID, Falling> FALLING = new HashMap<>();

    private ChibakuFall() {
    }

    /** Apunta de donde sale, por si el juego se cae antes de que vuelva. */
    static void remember(ServerLevel level, LivingEntity entity, Vec3 origin) {
        ChibakuReturns.of(level.getServer()).put(entity.getUUID(), new Place(level.dimension().location().toString(), origin));
    }

    static void forget(MinecraftServer server, UUID id) {
        FALLING.remove(id);
        ChibakuReturns.of(server).remove(id);
    }

    /** El golpe, tambien a los no-muertos: alli los curaba. No empuja: se cae en vertical, donde se ha mirado que hay suelo. */
    static void strike(ServerPlayer caster, LivingEntity target) {
        target.invulnerableTime = 0; // uno recibido justo antes se lo comeria
        Vec3 motion = target.getDeltaMovement();
        target.hurt(target.level().damageSources().indirectMagic(caster, caster), DAMAGE);
        target.setDeltaMovement(motion);
        target.hurtMarked = true;
    }

    /** Cae, con el dano limitado. */
    static void drop(ServerLevel level, LivingEntity entity, Vec3 origin) {
        fall(level, entity, origin, false);
    }

    /** Baja despacio y sin dano. */
    static void gentle(ServerLevel level, LivingEntity entity, Vec3 origin) {
        fall(level, entity, origin, true);
    }

    private static void fall(ServerLevel level, LivingEntity entity, Vec3 origin, boolean gentle) {
        if (!entity.isAlive() || entity.level() != level) {
            forget(level.getServer(), entity.getUUID());
            return;
        }
        if (!hasFloor(level, entity.blockPosition(), origin)) {
            ground(level, entity, origin);
            return;
        }
        boolean slow = gentle && !entity.hasEffect(MobEffects.SLOW_FALLING);
        if (slow) {
            entity.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, LIMIT_TICKS, 0, false, false, true));
        }
        entity.resetFallDistance();
        FALLING.put(entity.getUUID(), new Falling(entity, level, origin, slow, level.getGameTime()));
    }

    /** Lo deja donde lo cogieron; si ya no hay suelo, en el sitio firme mas cercano. Si han puesto algo ahi, un poco mas arriba. */
    static void ground(ServerLevel level, LivingEntity entity, Vec3 origin) {
        Vec3 at = origin;
        if (!hasFloor(level, BlockPos.containing(origin), origin)) {
            BlockPos from = BlockPos.containing(origin); // primero a su altura; si no, donde sea
            origin = firm(level, from, from.getY() - CLIFF, from.getY() + CLIFF)
                    .or(() -> firm(level, from, level.getMinBuildHeight() + 1, level.getMaxBuildHeight() - 2)).orElse(origin);
            at = origin;
        }
        AABB body = entity.getBoundingBox().move(origin.subtract(entity.position()));
        for (int up = 0; up < 8 && !level.noBlockCollision(entity, body.move(0.0D, up, 0.0D).deflate(0.01D)); up++) {
            at = origin.add(0.0D, up + 1.0D, 0.0D);
        }
        if (entity instanceof ServerPlayer player && player.hasDisconnected()) {
            player.moveTo(at.x, at.y, at.z);
            player.setDeltaMovement(Vec3.ZERO);
            player.resetFallDistance();
        } else {
            ChibakuPrison.put(entity, at);
        }
        forget(level.getServer(), entity.getUUID());
    }

    private static Optional<Vec3> firm(ServerLevel level, BlockPos from, int lowest, int highest) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        return SafeLanding.find((x, y, z) -> ArrivalTerrain.cell(level, pos.set(x, y, z)), from.getX(), from.getY(), from.getZ(), lowest, highest)
                .map(spot -> new Vec3(spot.x() + 0.5D, spot.y(), spot.z() + 0.5D));
    }

    /** Si al caer en vertical encuentra suelo firme antes de pasar un precipicio. */
    private static boolean hasFloor(ServerLevel level, BlockPos from, Vec3 origin) {
        BlockPos.MutableBlockPos pos = from.mutable();
        int lowest = (int) Math.floor(origin.y) - CLIFF - 1;
        for (; pos.getY() >= lowest && pos.getY() >= level.getMinBuildHeight(); pos.move(0, -1, 0)) {
            if (ArrivalTerrain.cell(level, pos) == SafeLanding.Cell.DANGER) {
                return false;
            }
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() || !level.getFluidState(pos).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    static void tick(MinecraftServer server) {
        for (Iterator<Falling> all = FALLING.values().iterator(); all.hasNext();) {
            Falling falling = all.next();
            LivingEntity entity = falling.entity();
            long age = falling.level().getGameTime() - falling.since();
            boolean gone = !entity.isAlive() || entity.isRemoved() || entity.level() != falling.level();
            if (gone || age > LIMIT_TICKS || age > SETTLE_TICKS && (entity.onGround() || entity.isInWater())) {
                all.remove();
                ChibakuReturns.of(server).remove(entity.getUUID());
                if (falling.gentle() && entity.isAlive()) {
                    entity.removeEffect(MobEffects.SLOW_FALLING);
                }
            } else {
                entity.fallDistance = Math.min(entity.fallDistance, MAX_FALL);
            }
        }
    }

    /** Se va a media caida: al volver, en el suelo. */
    static void quit(ServerPlayer player) {
        Falling falling = FALLING.get(player.getUUID());
        if (falling != null) {
            land(falling);
        }
    }

    static void closeAll() {
        for (Falling falling : new java.util.ArrayList<>(FALLING.values())) {
            land(falling);
        }
        FALLING.clear();
    }

    private static void land(Falling falling) {
        if (falling.gentle()) {
            falling.entity().removeEffect(MobEffects.SLOW_FALLING);
        }
        if (falling.entity().isAlive()) {
            ground(falling.level(), falling.entity(), falling.origin());
        }
    }

    /** Entra en el mundo alguien que se quedo a medias (un cierre de golpe, o su trozo de mundo descargado). */
    static void comeBack(ServerLevel level, LivingEntity entity) {
        ChibakuReturns returns = ChibakuReturns.of(level.getServer());
        Place place = returns.isEmpty() ? null : returns.get(entity.getUUID());
        if (place == null || ChibakuPrison.holds(entity) || FALLING.containsKey(entity.getUUID())) {
            return;
        }
        level.getServer().tell(new net.minecraft.server.TickTask(level.getServer().getTickCount(), () -> {
            if (entity.level() == level && level.dimension().location().toString().equals(place.dimension())) {
                EntombedEffect.release(entity);
                entity.removeEffect(MobEffects.SLOW_FALLING);
                ground(level, entity, place.at());
            } else {
                returns.remove(entity.getUUID());
            }
        }));
    }
}

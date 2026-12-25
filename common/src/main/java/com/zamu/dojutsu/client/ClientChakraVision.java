package com.zamu.dojutsu.client;

import com.zamu.dojutsu.domain.vision.ChakraVisionRelations;
import com.zamu.dojutsu.domain.vision.EntityRelationship;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

/**
 * El contorno de la chakra vision, que solo existe en el cliente de quien lleva el ojo (DJT-516). Lo consultan los mixins de cada
 * loader por cada criatura que se dibuja, asi que la relacion de cada tipo se resuelve una sola vez (F10/DJT-222).
 */
public final class ClientChakraVision {

    /** Hasta donde llega ({@code distance=0..30} del datapack). */
    static final double RADIUS = 30.0D;

    private static final Map<EntityType<?>, Optional<EntityRelationship>> BY_TYPE = new ConcurrentHashMap<>();

    private static boolean active;

    private ClientChakraVision() {
    }

    /** Lo que ha dicho el servidor. */
    public static void set(boolean value) {
        active = value;
    }

    /** Al salir de la partida. */
    public static void clear() {
        active = false;
    }

    /** Si quien mira ve el contorno de esa criatura. */
    public static boolean highlights(Entity target, Entity viewer) {
        return active && viewer != null && target != viewer && target instanceof LivingEntity living && living.isAlive()
                && target.distanceToSqr(viewer) <= RADIUS * RADIUS && relationOf(target).isPresent();
    }

    /** El color de su contorno. */
    public static int colour(Entity target, Entity viewer, int vanilla) {
        return highlights(target, viewer) ? relationOf(target).orElseThrow().rgb() : vanilla;
    }

    private static Optional<EntityRelationship> relationOf(Entity target) {
        return BY_TYPE.computeIfAbsent(target.getType(), type -> ChakraVisionRelations.of(EntityType.getKey(type).toString()));
    }
}

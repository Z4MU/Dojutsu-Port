package com.zamu.dojutsu.jutsu.effect;

import com.google.gson.JsonObject;
import com.zamu.dojutsu.entity.EarthGolemEntity;
import com.zamu.dojutsu.jutsu.JutsuEntry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Familia INVOCACION (F11/DJT-333): una criatura que se queda en el mundo, como el {@code summon iron_golem} de Earth Golem.
 *
 * <p>Parametros: {@code entity} (id de la entidad) · {@code forward} (bloques por delante, def. 2). Sale en el suelo; si delante no
 * cabe, mas cerca, y como mucho donde esta quien lanza.
 */
public final class SummonEffect implements JutsuEffect {

    /** Cuanto puede subir o bajar el suelo de delante. */
    private static final double GROUND_UP = 2.0D;
    private static final double GROUND_DOWN = 6.0D;

    public record Params(String entity, double forward, EffectSfx sfx) {

        public static Params parse(JsonObject json) {
            return new Params(GsonHelper.getAsString(json, "entity", ""), GsonHelper.getAsDouble(json, "forward", 2.0D),
                    EffectSfx.parse(json));
        }
    }

    @Override
    public void apply(ServerLevel level, LivingEntity caster, JutsuEntry jutsu) {
        Params params = Params.parse(jutsu.effectParams().getAsJsonObject());
        ResourceLocation id = ResourceLocation.tryParse(params.entity());
        EntityType<?> type = id == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
        Entity summoned = type == null ? null : type.create(level);
        if (summoned == null) {
            throw new IllegalArgumentException("entidad desconocida en " + jutsu.id() + ": " + params.entity());
        }
        Vec3 at = placeFor(level, caster, summoned, params.forward());
        summoned.moveTo(at.x, at.y, at.z, caster.getYRot(), 0.0F);
        summoned.setYHeadRot(caster.getYRot());
        summoned.setYBodyRot(caster.getYRot());
        if (summoned instanceof EarthGolemEntity golem) {
            golem.setCreator(caster);
            golem.startRising();
        }
        level.addFreshEntity(summoned);
        params.sfx().play(level, at.x, at.y, at.z);
    }

    private static Vec3 placeFor(ServerLevel level, LivingEntity caster, Entity summoned, double forward) {
        Vec3 ahead = Vec3.directionFromRotation(0.0F, caster.getYRot());
        for (double distance = forward; distance >= 1.0D; distance -= 0.5D) {
            Vec3 over = caster.position().add(ahead.scale(distance));
            BlockHitResult ground = level.clip(new ClipContext(over.add(0.0D, GROUND_UP, 0.0D),
                    over.subtract(0.0D, GROUND_DOWN, 0.0D), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
            if (ground.getType() == HitResult.Type.MISS) {
                continue;
            }
            Vec3 feet = ground.getLocation();
            if (level.noCollision(summoned, summoned.getDimensions(summoned.getPose()).makeBoundingBox(feet).deflate(1.0E-3D))) {
                return feet;
            }
        }
        return caster.position();
    }
}

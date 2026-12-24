package com.zamu.dojutsu.jutsu.effect;

import com.google.gson.JsonObject;
import com.zamu.dojutsu.core.ServerTickDispatcher;
import com.zamu.dojutsu.entity.JutsuVisual;
import com.zamu.dojutsu.entity.ProjectileAnimationSpec;
import com.zamu.dojutsu.entity.WaveGrowth;
import com.zamu.dojutsu.items.JutsuModelData;
import com.zamu.dojutsu.registry.ModItems;
import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * El modelo que deja un proyectil donde choca (F11/DJT-312): la cupula del Rasenshuriken. Solo se ve; no hace dano.
 *
 * <p>{@code "impactModel3d": true} · {@code impactScale} (def. 1) · {@code impactLifetimeTicks} (def. 30) ·
 * {@code impactAnimation} (como {@code animation}; sin ella, quieto). Sus fotogramas van detras de los del vuelo; entre los dos,
 * diez como mucho. {@code impactFlash}: un destello blanco al chocar · {@code impactSmoke}: volutas de humo que suben (DJT-318) ·
 * {@code impactOpensFrom} (DJT-408): no se apoya en el suelo ni se encoge; se abre donde acaba el proyectil, desde esa parte de su
 * tamano, y pasa sus fotogramas una vez.
 */
public record ImpactModel(float scale, int lifetimeTicks, ProjectileAnimationSpec animation, boolean flash, int smoke, int firstFrame,
        Optional<WaveGrowth> opening) {

    private static final ProjectileAnimationSpec STILL = new ProjectileAnimationSpec(0.0F, 0.0F, 0.0F, 0.0F, 1, 2);

    /** Hasta donde se busca el suelo: el choque contra una persona es a la altura del pecho. */
    private static final double GROUND_SEARCH = 2.5D;

    private static final double WALL_CLEARANCE = 0.3D;

    /** Lo que tarda en encogerse un modelo puesto en el mundo: el estallido blanco va con ello. */
    private static final int FADE_TICKS = 4;

    static Optional<ImpactModel> parse(JsonObject json) {
        if (!GsonHelper.getAsBoolean(json, "impactModel3d", false)) {
            return Optional.empty();
        }
        ProjectileAnimationSpec animation = STILL;
        if (json.has("impactAnimation")) {
            JsonObject wrapped = new JsonObject();
            wrapped.add("animation", json.get("impactAnimation"));
            animation = ProjectileAnimationSpec.parse(wrapped);
        }
        int firstFrame = ProjectileAnimationSpec.parse(json).frames();
        if (firstFrame + animation.frames() > ProjectileAnimationSpec.MAX_FRAMES) {
            throw new IllegalArgumentException("entre el vuelo y el choque hay mas de " + ProjectileAnimationSpec.MAX_FRAMES + " fotogramas");
        }
        int lifetime = Math.max(1, GsonHelper.getAsInt(json, "impactLifetimeTicks", 30));
        Optional<WaveGrowth> opening = json.has("impactOpensFrom")
                ? Optional.of(new WaveGrowth(GsonHelper.getAsFloat(json, "impactOpensFrom"), lifetime)) : Optional.empty();
        return Optional.of(new ImpactModel(GsonHelper.getAsFloat(json, "impactScale", 1.0F), lifetime, animation,
                GsonHelper.getAsBoolean(json, "impactFlash", false),
                Math.clamp(GsonHelper.getAsInt(json, "impactSmoke", 0), 0, MAX_SMOKE), firstFrame, opening));
    }

    private static final int MAX_SMOKE = 60;

    /** Destello y humo: nacen por todo el modelo y suben, que es lo que distingue el humo quieto de una roca. */
    private void puff(ServerLevel level, Vec3 center) {
        double middle = center.y + scale * 0.5D;
        if (flash) {
            level.sendParticles(ParticleTypes.FLASH, center.x, middle, center.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        for (int i = 0; i < smoke; i++) {
            // count 0: los tres valores siguientes son la direccion y el ultimo la velocidad
            level.sendParticles(i % 2 == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.WHITE_SMOKE,
                    center.x + (level.random.nextDouble() - 0.5D) * scale, middle + level.random.nextDouble() * scale * 0.5D,
                    center.z + (level.random.nextDouble() - 0.5D) * scale, 0, 0.0D, 1.0D, 0.0D, 0.08D);
        }
    }

    void spawn(ServerLevel level, String jutsuId, Vec3 at, Entity projectile) {
        int base = JutsuModelData.worldModelOf(jutsuId);
        if (base == 0) {
            return;
        }
        ItemStack model = new ItemStack(ModItems.JUTSU.get());
        model.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(base));
        if (opening.isPresent()) {
            JutsuVisual visual = JutsuVisual.create(level, model, scale, animation, lifetimeTicks, false, 0, firstFrame, at, 0.0F, null);
            visual.growAs(opening.get());
            visual.playOnce();
            visual.clearNearCamera();
            visual.show();
            return;
        }
        // Un poco hacia atras: contra un muro, el punto del choque esta en su cara y la busqueda chocaria con el (DJT-330)
        Vec3 clear = at.subtract(projectile.getDeltaMovement().normalize().scale(WALL_CLEARANCE));
        BlockHitResult ground = level.clip(new ClipContext(clear.add(0.0D, 0.1D, 0.0D), clear.subtract(0.0D, GROUND_SEARCH, 0.0D),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, projectile));
        Vec3 center = ground.getType() == HitResult.Type.MISS ? at : ground.getLocation();
        JutsuVisual.create(level, model, scale, animation, lifetimeTicks, true, 0, firstFrame, center, 0.0F, null).show();
        puff(level, center);
        ServerTickDispatcher.get().scheduler().schedule(Math.max(1, lifetimeTicks - FADE_TICKS),
                () -> level.sendParticles(ParticleTypes.POOF, center.x, center.y + scale * 0.5D, center.z,
                        Math.round(20 * scale), scale * 0.6D, scale * 0.35D, scale * 0.6D, 0.1D));
    }
}

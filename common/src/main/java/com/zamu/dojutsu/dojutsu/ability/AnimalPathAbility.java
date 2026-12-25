package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.dojutsu.EyeFx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.phys.Vec3;

/**
 * Camino Animal (Rinnegan, DJT-513): invoca un lobo domado que no se va. {@code rinnegan/six_paths/animal}.
 *
 * <p>Como en el datapack, no se lanza ni cobra si hay un lobo invocado a diez bloques o menos, sea de quien sea.
 */
public final class AnimalPathAbility implements EyeAbility {

    static final String TAG = "dojutsu.animal_path";
    static final double ANOTHER_WITHIN = 10.0D;

    @Override
    public int chakraCost() {
        return 300;
    }

    @Override
    public int strainCost() {
        return 0;
    }

    @Override
    public int cooldownTicks() {
        return 600; // d.animal_cd
    }

    @Override
    public int sharedCooldownTicks(String eyeId) {
        return 40; // d.rin_timer
    }

    @Override
    public boolean canApply(EyeAbilityContext context) {
        ServerPlayer caster = context.caster();
        return context.level().getEntitiesOfClass(Wolf.class, caster.getBoundingBox().inflate(ANOTHER_WITHIN),
                wolf -> wolf.isAlive() && wolf.getTags().contains(TAG) && wolf.distanceTo(caster) <= ANOTHER_WITHIN).isEmpty();
    }

    @Override
    public String cannotApplyKey(EyeAbilityContext context) {
        return "ability.dojutsu.animal_path.already";
    }

    @Override
    public void execute(EyeAbilityContext context) {
        ServerPlayer caster = context.caster();
        ServerLevel level = context.level();
        Wolf wolf = EntityType.WOLF.create(level);
        if (wolf == null) {
            return; // solo si el mundo tiene desactivado al lobo
        }
        caster.swing(InteractionHand.MAIN_HAND, true);
        wolf.moveTo(caster.getX(), caster.getY(), caster.getZ(), caster.getYRot(), 0.0F);
        wolf.finalizeSpawn(level, level.getCurrentDifficultyAt(wolf.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
        wolf.tame(caster);
        wolf.addTag(TAG);
        level.addFreshEntity(wolf);
        for (int i = 0; i < 24; i++) { // el humo blanco de una invocacion
            Vec3 at = EyeFx.near(level, wolf.position().add(0.0D, 0.4D, 0.0D), 0.7D, 0.4D);
            EyeFx.show(level, ParticleTypes.CLOUD, at, at.subtract(wolf.position()).scale(0.06D));
        }
    }
}

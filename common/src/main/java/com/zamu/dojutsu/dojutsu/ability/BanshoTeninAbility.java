package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.dojutsu.EyeFx;
import java.util.List;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Bansho Ten'in / "Universal Pull" (Rinnegan): atracción en área — <b>tira</b> de las entidades cercanas hacia
 * el lanzador. Complemento de {@link ShinraTenseiAbility}; clona la plantilla de {@link AmaterasuAbility}.
 * {@code [S05]}, {@code rinnegan/bansho_tenin}.
 *
 * <p>Coste <b>360 chakra</b> (verificado: {@code bansho_tenin/cast} {@code d.chakra matches 360..}; el datapack
 * atrae a las entidades a {@code distance 0..5}). Sin daño (solo reposiciona), fiel al efecto de atracción.
 */
public final class BanshoTeninAbility implements EyeAbility {

    private static final int CHAKRA_COST = 360;
    private static final int STRAIN_COST = 0; // el datapack no añade eye_strain en Bansho Ten'in
    private static final double RADIUS = 5.0; // distance 0..5 del datapack
    private static final double PULL_HORIZONTAL = 1.2;
    private static final double PULL_VERTICAL = 0.25;

    private static final int PULL_TICKS = 10;
    private static final int STRANDS = 4;
    private static final DustParticleOptions STRAND = EyeFx.dust(0xE8E4F0, 0.5F);

    @Override
    public int chakraCost() {
        return CHAKRA_COST;
    }

    @Override
    public int strainCost() {
        return STRAIN_COST;
    }

    @Override
    public int cooldownTicks() {
        return 300; // espera propia del datapack (DJT-351)
    }

    @Override
    public int sharedCooldownTicks(String eyeId) {
        return 40; // d.rin_timer
    }

    /** Sin nadie a quien atraer no se cobra: en el datapack el coste sale al acertar (DJT-354). */
    @Override
    public boolean canApply(EyeAbilityContext context) {
        ServerPlayer caster = context.caster();
        return !EyeAbilityEffects.livingAround(context.level(), caster, caster.position(), RADIUS).isEmpty();
    }

    @Override
    public void execute(EyeAbilityContext context) {
        ServerPlayer caster = context.caster();
        ServerLevel level = context.level();
        Vec3 origin = caster.position();
        List<LivingEntity> targets = EyeAbilityEffects.livingAround(level, caster, origin, RADIUS);
        for (LivingEntity target : targets) {
            // atracción: desde la entidad hacia el lanzador (invierte el origen y el destino)
            Vec3 pull = EyeAbilityEffects.launchDirection(target.position(), origin, PULL_HORIZONTAL, PULL_VERTICAL);
            EyeAbilityEffects.impulse(target, pull);
        }
        EyeFx.overTicks(level, caster, PULL_TICKS, tick -> targets.stream().filter(LivingEntity::isAlive)
                .forEach(target -> drawPull(level, caster, target, tick)));
    }

    /** Lineas claras que van del objetivo a la mano y el polvo que arrastran sus pies (DJT-358). Nada morado. */
    private static void drawPull(ServerLevel level, ServerPlayer caster, LivingEntity target, int tick) {
        Vec3 hand = EyeFx.hand(caster);
        Vec3 body = target.getBoundingBox().getCenter();
        Vec3 path = hand.subtract(body);
        if (tick <= PULL_TICKS / 2 && path.lengthSqr() > 1.0D) {
            int points = (int) (path.length() * 3.0D);
            for (int strand = 0; strand < STRANDS; strand++) {
                Vec3 start = EyeFx.around(body, path, Math.PI * 2.0D * strand / STRANDS + 0.4D, 0.7D);
                for (int i = 0; i < points; i++) {
                    EyeFx.show(level, STRAND, start.lerp(hand, (double) i / points));
                }
            }
        }
        for (int i = 0; i < 4; i++) {
            EyeFx.groundChip(level, EyeFx.near(level, target.position(), 0.4D, 0.0D), new Vec3(0.0D, 0.5D, 0.0D));
        }
        if (tick == PULL_TICKS) { // ya ha llegado
            for (int i = 0; i < 10; i++) {
                EyeFx.show(level, ParticleTypes.POOF, EyeFx.near(level, target.position(), 0.5D, 0.1D));
            }
        }
    }
}

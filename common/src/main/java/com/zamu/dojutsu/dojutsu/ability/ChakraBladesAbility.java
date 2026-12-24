package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.dojutsu.EyeFx;
import com.zamu.dojutsu.entity.NinjaProjectile;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Chakra Blades (Mangekyō de Shin): una <b>bandada de cuchillas</b> de chakra que vuela cortando todo lo que
 * encuentra a su paso. Roster de Mangekyō, lote 6. {@code [S05]},
 * {@code sharingan/mangekyo/shin/blades/cast} → {@code summon} → {@code run}.
 *
 * <p>Mismo esqueleto que {@link HinokagutsuchiAbility} (proyectil con aura persistente vía
 * {@code withFlightTick}), pero <b>corta en vez de quemar</b>: en {@code distance 0..5} aplica
 * {@code instant_damage} amp 0 cada tick de vuelo ({@link MobEffects#HARM}, que cura no-muertos), sin fuego ni
 * detonación final — es una habilidad de <b>hostigamiento rápido</b> (cd 60t, el más corto del roster) frente a
 * los ultimates de Madara/Indra.
 *
 * <p>Coste <b>20 chakra / +6 eye_strain</b> (verificado: {@code blades/cast}; exento con ojo eterno) y
 * <b>cooldown 60 ticks</b> ({@code mangekyo_time 60}).
 */
public final class ChakraBladesAbility implements EyeAbility {

    private static final int CHAKRA_COST = 20;
    private static final int STRAIN_COST = 6;
    private static final int COOLDOWN_TICKS = 60; // mangekyo_time 60

    private static final int PROJECTILE_LIFETIME = 40;
    private static final float PROJECTILE_SPEED = 1.6f;
    private static final double CUT_RADIUS = 5.0; // distance 0..5 del run
    private static final int HARM_AMPLIFIER = 0;  // instant_damage amp 0

    private static final int BLADES = 6;
    private static final DustParticleOptions EDGE = EyeFx.dust(0xC4CAD4, 0.5F);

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
        return COOLDOWN_TICKS;
    }

    @Override
    public void execute(EyeAbilityContext context) {
        ServerPlayer caster = context.caster();
        ServerLevel level = context.level();
        NinjaProjectile blades = NinjaProjectile.create(level, caster)
                .withoutItem()
                .withGravity(0.0)
                .withLifetime(PROJECTILE_LIFETIME)
                .withFlightTick(projectile -> cut(caster, projectile));
        blades.launch(caster.getLookAngle(), PROJECTILE_SPEED);
        level.addFreshEntity(blades);
    }

    /** Cada tick de vuelo: corta a las entidades cercanas (el bucle {@code run} del datapack). */
    private static void cut(ServerPlayer caster, NinjaProjectile blades) {
        if (!(blades.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 pos = blades.position();
        for (LivingEntity target : EyeAbilityEffects.livingAround(level, caster, pos, CUT_RADIUS)) {
            target.addEffect(new MobEffectInstance(MobEffects.HARM, 1, HARM_AMPLIFIER)); // vanilla cura no-muertos
        }
        drawBlades(level, blades);
    }

    /** Un abanico de esquirlas de metal oscuro con el filo claro, girando (DJT-359). El datapack usa netherita. */
    private static void drawBlades(ServerLevel level, NinjaProjectile blades) {
        ItemParticleOption metal = new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.NETHERITE_INGOT));
        Vec3 center = blades.getBoundingBox().getCenter();
        Vec3 flight = blades.getDeltaMovement();
        for (int i = 0; i < BLADES; i++) {
            double angle = Math.PI * 2.0D * i / BLADES + blades.tickCount * 0.5D;
            for (double radius = 0.4D; radius <= 1.0D; radius += 0.3D) {
                EyeFx.show(level, metal, EyeFx.around(center, flight, angle, radius));
            }
            EyeFx.show(level, EDGE, EyeFx.around(center, flight, angle, 1.2D));
            EyeFx.show(level, EDGE, EyeFx.around(center.add(flight.scale(0.5D)), flight, angle + 0.25D, 1.2D));
        }
    }
}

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
 * Shinra Tensei / "Almighty Push" (Rinnegan): repulsión en área — <b>empuja</b> a las entidades cercanas lejos
 * del lanzador y las daña. Clona la plantilla de {@link AmaterasuAbility} (DJT-118) para un efecto novedoso
 * (manipulación de velocidad). {@code [S05]}, {@code rinnegan/six_paths/deva} / {@code shinra_tensei}.
 *
 * <p>Coste <b>600 chakra</b> (verificado: {@code rinne_sharingan/shinra_tensei/cast} {@code d.chakra matches
 * 600..}). El datapack empuja con explosiones de {@code tnt_minecart}; aquí es un impulso de velocidad directo
 * (equivalente, sin destruir el terreno). Ajuste de fuerza/daño → balance (F10).
 */
public final class ShinraTenseiAbility implements EyeAbility {

    private static final String RINNE_SHARINGAN = "rinne_sharingan";
    private static final int CHAKRA_COST = 600;
    private static final int STRAIN_COST = 0; // el datapack no añade eye_strain en el Deva/Shinra Tensei
    private static final double RADIUS = 6.0;
    private static final double PUSH_HORIZONTAL = 1.6;
    private static final double PUSH_VERTICAL = 0.5;
    private static final float DAMAGE = 4.0f;

    /** Lo que tarda el polvo en llegar al borde: 0.3 segundos. El golpe es inmediato. */
    private static final int WAVE_TICKS = 6;
    private static final int SPOKES = 18;
    private static final DustParticleOptions STREAK = EyeFx.dust(0xD9D4C8, 0.7F);

    @Override
    public int chakraCost() {
        return CHAKRA_COST;
    }

    @Override
    public int strainCost() {
        return STRAIN_COST;
    }

    /**
     * Las dos versiones del datapack esperan distinto (DJT-351): la del Rinnegan ({@code deva}), 200 propios y 40
     * comunes; la del Rinne Sharingan ({@code shinra_tensei/summon}), solo 300 comunes, que bloquean las demas.
     */
    @Override
    public int cooldownTicks(String eyeId) {
        return RINNE_SHARINGAN.equals(eyeId) ? 0 : 200;
    }

    @Override
    public int sharedCooldownTicks(String eyeId) {
        return RINNE_SHARINGAN.equals(eyeId) ? 300 : 40;
    }

    @Override
    public void execute(EyeAbilityContext context) {
        ServerPlayer caster = context.caster();
        ServerLevel level = context.level();
        Vec3 origin = caster.position();
        List<LivingEntity> targets = EyeAbilityEffects.livingAround(level, caster, origin, RADIUS);
        for (LivingEntity target : targets) {
            // empuje: desde el lanzador hacia la entidad (lejos)
            Vec3 push = EyeAbilityEffects.launchDirection(origin, target.position(), PUSH_HORIZONTAL, PUSH_VERTICAL);
            EyeAbilityEffects.impulse(target, push);
            EyeAbilityEffects.damage(level, caster, target, DAMAGE);
        }
        EyeFx.overTicks(level, caster, WAVE_TICKS, tick -> drawWave(level, origin, RADIUS * tick / WAVE_TICKS));
    }

    /**
     * La fuerza no se ve: se ve lo que empuja (DJT-357). Un anillo que levanta el suelo que pisa y rayas de aire hacia
     * fuera. Antes eran ocho explosiones, y aqui no estalla nada.
     */
    private static void drawWave(ServerLevel level, Vec3 origin, double radius) {
        int chips = (int) (12 + radius * 8);
        for (int i = 0; i < chips; i++) {
            double angle = Math.PI * 2.0D * i / chips;
            Vec3 out = new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
            Vec3 at = origin.add(out.scale(radius));
            EyeFx.groundChip(level, at, out.add(0.0D, 0.6D, 0.0D));
            if (i % 3 == 0) {
                EyeFx.show(level, ParticleTypes.POOF, at.add(0.0D, 0.2D, 0.0D), out.scale(0.25D));
            }
        }
        for (int i = 0; i < SPOKES; i++) {
            double angle = Math.PI * 2.0D * i / SPOKES;
            Vec3 out = new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
            double height = 0.6D + i % 3 * 0.5D;
            for (int step = 0; step < 4; step++) {
                EyeFx.show(level, STREAK, origin.add(out.scale(radius - step * 0.25D)).add(0.0D, height, 0.0D));
            }
        }
    }
}

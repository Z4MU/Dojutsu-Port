package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.dojutsu.EyeFx;
import com.zamu.dojutsu.dojutsu.EyeModels;
import com.zamu.dojutsu.entity.JutsuVisual;
import com.zamu.dojutsu.entity.NinjaProjectile;
import com.zamu.dojutsu.entity.ProjectileAnimationSpec;
import com.zamu.dojutsu.network.VictimViewPayload;
import java.util.Optional;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

/**
 * Beams of Light (Mangekyō de Shisui): el <b>rayo dirigido</b> que sale disparado hacia el objetivo cercano,
 * <b>lo clava en el sitio</b> y arrasa la zona a su paso. Segunda técnica de Shisui, junto a
 * {@link KotoamatsukamiAbility}. {@code [S05]}, {@code sharingan/mangekyo/shisui/beams_of_light} →
 * {@code summon_beam} → {@code run_beams_of_light} + {@code beam_hit}.
 *
 * <p><b>La habilidad más cara del roster:</b> <b>80 chakra / +20 eye_strain</b> (exento con ojo eterno) y
 * <b>cooldown 800 ticks</b> (40 s, {@code mangekyo_time 800}) — verificado en {@code beams_of_light}. Acorde a su
 * efecto: el objetivo queda <b>inmovilizado</b> ({@code beam_hit}: {@code slowness}/{@code jump_boost}/
 * {@code mining_fatigue} amp 128) mientras el rayo viaja hacia él dañando en {@code distance 0..8}.
 *
 * <p>Lleva {@code no_cast_nby}, así que implementa {@link #canApply} y <b>no cobra sin objetivo</b>.
 */
public final class BeamsOfLightAbility implements EyeAbility {

    private static final int CHAKRA_COST = 80;
    private static final int STRAIN_COST = 20;
    private static final int COOLDOWN_TICKS = 800; // mangekyo_time 800 (el mas largo del catalogo)

    private static final double RANGE = 10.0;      // distance 0..10 del cast
    private static final double BEAM_RADIUS = 8.0; // distance 0..8 del run
    private static final int HARM_AMPLIFIER = 1;   // instant_damage amp 1
    private static final int ROOT_TICKS = 60;      // el objetivo queda clavado mientras el rayo llega
    private static final int ROOT_AMPLIFIER = 128; // slowness/jump_boost/mining_fatigue amp 128 (beam_hit)
    private static final int PROJECTILE_LIFETIME = 60;
    private static final float PROJECTILE_SPEED = 1.4f;

    private static final DustParticleOptions GOLD = EyeFx.dust(0xFFD84A, 1.0F);

    // Columnas de luz (DJT-364): solo dibujo, fijas sobre la victima mientras esta clavada
    private static final double COLUMN_HEIGHT = 15.0D; // lo que mide el modelo
    private static final int COLUMN_FALL = 4;
    private static final int WIDE_AT = 6;              // antes cae un hilo; despues, la ancha y las finas
    private static final int THIN_COLUMNS = 5;
    private static final int THIN_EVERY = 3;
    private static final double GROUND_SEARCH = 8.0D;
    private static final double VIEW_CLEARANCE = 2.5D; // ninguna fina cae mas cerca de quien lanza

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
    public boolean canApply(EyeAbilityContext context) {
        return target(context).isPresent(); // "Nothing nearby" (no_cast_nby del cast)
    }

    @Override
    public void execute(EyeAbilityContext context) {
        ServerPlayer caster = context.caster();
        ServerLevel level = context.level();
        target(context).ifPresent(victim -> strike(level, caster, victim));
    }

    /** Todo lo que le pasa a la victima. */
    static void strike(ServerLevel level, ServerPlayer caster, LivingEntity victim) {
        root(victim); // beam_hit: lo clava en el sitio
        if (victim instanceof ServerPlayer player) {
            VictimViewPayload.send(player, VictimViewPayload.Kind.LIGHT); // la luz le cae encima (DJT-396)
        }
        drawColumns(level, caster, victim.position());
        NinjaProjectile beam = NinjaProjectile.create(level, caster)
                .withoutItem()
                .withGravity(0.0)
                .withLifetime(PROJECTILE_LIFETIME)
                .withFlightTick(projectile -> sear(caster, projectile));
        // dirigido: sale hacia el objetivo, no a donde mira
        beam.launch(victim.position().add(0, victim.getBbHeight() / 2, 0)
                .subtract(caster.getEyePosition()).normalize(), PROJECTILE_SPEED);
        level.addFreshEntity(beam);
    }

    /** Entidad mas cercana en rango (misma busqueda para {@link #canApply} y {@link #execute}). */
    private static Optional<LivingEntity> target(EyeAbilityContext context) {
        ServerPlayer caster = context.caster();
        return EyeAbilityEffects.nearestLiving(context.level(), caster, caster.position(), RANGE);
    }

    /** Clava al objetivo en el sitio ({@code beam_hit} del datapack). Sin volutas, que girarian delante de su cara. */
    private static void root(LivingEntity victim) {
        victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ROOT_TICKS, ROOT_AMPLIFIER, false, false, true));
        victim.addEffect(new MobEffectInstance(MobEffects.JUMP, ROOT_TICKS, ROOT_AMPLIFIER, false, false, true));
        victim.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, ROOT_TICKS, ROOT_AMPLIFIER, false, false, true));
    }

    /** Cada tick de vuelo: arrasa en radio 8 (el bucle {@code run_beams_of_light}). */
    private static void sear(ServerPlayer caster, NinjaProjectile beam) {
        if (!(beam.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 pos = beam.position();
        for (LivingEntity victim : EyeAbilityEffects.livingAround(level, caster, pos, BEAM_RADIUS)) {
            victim.addEffect(new MobEffectInstance(MobEffects.HARM, 1, HARM_AMPLIFIER)); // vanilla cura no-muertos
        }
        // del haz solo queda un destello dorado: lo que se ve son las columnas
        for (int i = 0; i < 6; i++) {
            EyeFx.show(level, i % 2 == 0 ? GOLD : ParticleTypes.END_ROD, EyeFx.near(level, EyeFx.ahead(level, beam), 0.3D, 0.3D));
        }
    }

    /** Un hilo de luz cae sobre la victima; luego, una columna ancha y varias finas alrededor. */
    private static void drawColumns(ServerLevel level, ServerPlayer caster, Vec3 center) {
        double turn = level.random.nextDouble() * Math.PI * 2.0D;
        EyeFx.overTicks(level, caster, WIDE_AT + THIN_COLUMNS * THIN_EVERY, step -> {
            if (step == 1) {
                dropColumn(level, caster, center, false, WIDE_AT + COLUMN_FALL);
            } else if (step == WIDE_AT) {
                dropColumn(level, caster, center, true, ROOT_TICKS - step);
            } else if (step > WIDE_AT && (step - WIDE_AT) % THIN_EVERY == 0) {
                int i = (step - WIDE_AT) / THIN_EVERY;
                double angle = turn + Math.PI * 2.0D * i * 2.0D / THIN_COLUMNS; // salteadas, no en corro
                double radius = 3.0D + level.random.nextDouble() * 3.5D;
                Vec3 at = center.add(Math.cos(angle) * radius, 0.0D, Math.sin(angle) * radius);
                if (at.distanceTo(caster.position()) > VIEW_CLEARANCE) {
                    dropColumn(level, caster, at, false, ROOT_TICKS - step);
                }
            }
        });
    }

    /** Una columna que cae del cielo hasta el suelo que haya debajo de ese punto. No golpea: eso lo hace el haz. */
    private static void dropColumn(ServerLevel level, ServerPlayer caster, Vec3 at, boolean wide, int ticks) {
        Vec3 from = at.add(0.0D, 0.5D, 0.0D);
        Vec3 ground = level.clip(new ClipContext(from, from.add(0.0D, -GROUND_SEARCH, 0.0D), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, caster)).getLocation();
        // al doble: la escala de un modelo no pasa de 4 y el suyo va a la mitad. Las finas empiezan en el segundo fotograma
        JutsuVisual column = JutsuVisual.create(level, EyeModels.of("beams_of_light"), 2.0F,
                new ProjectileAnimationSpec(3.0F, 0.0F, 0.0F, 0.0F, wide ? 3 : 2, 2), ticks, false, 0, wide ? 0 : 1,
                ground.add(0.0D, COLUMN_HEIGHT / 2.0D, 0.0D), level.random.nextFloat() * 360.0F, null);
        column.descendFrom((float) COLUMN_HEIGHT, 0, COLUMN_FALL);
        column.endWith(wide ? 2 : 1);
        column.show();
    }
}

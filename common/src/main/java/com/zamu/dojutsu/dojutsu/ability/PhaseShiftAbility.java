package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.dojutsu.EyeFx;
import com.zamu.dojutsu.entity.NinjaProjectile;
import java.util.function.Predicate;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

/**
 * Phase Shift (Mangekyō de Shin): el <b>salto dimensional corto</b> — una grieta de chakra avanza unos instantes
 * y el lanzador <b>reaparece donde esta</b>. Roster de Mangekyō, lote 6. {@code [S05]},
 * {@code sharingan/mangekyo/shin/teleport/cast} → {@code summon} → {@code main}.
 *
 * <p><b>Teleporte "guiado", no instantaneo:</b> a diferencia del blink de {@link AmenotejikaraAbility} (que salta
 * al punto de mira al instante) o del {@link KamuiAbility} (que vuelve a una marca previa), aqui vuela un
 * <b>marcador</b> durante {@value #TRAVEL_TICKS} ticks y el lanzador aparece <b>donde haya llegado</b> — si choca
 * antes, el salto es mas corto. Fiel a {@code teleport/main}: al llegar, {@code slow_falling} para no morir de
 * caida.
 *
 * <p>Coste <b>100 chakra / +8 eye_strain</b> (verificado: {@code teleport/cast}; exento con ojo eterno) y
 * <b>cooldown 200 ticks</b> ({@code shin_timer 200}).
 */
public final class PhaseShiftAbility implements EyeAbility {

    private static final int CHAKRA_COST = 100;
    private static final int STRAIN_COST = 8;
    private static final int COOLDOWN_TICKS = 200; // shin_timer 200

    /** Ticks que vuela el marcador antes de arrastrar al lanzador ({@code shin_tptimer 10}). */
    private static final int TRAVEL_TICKS = 10;
    private static final float PROJECTILE_SPEED = 2.0f;
    private static final int SLOW_FALLING_TICKS = 100; // slow_falling al reaparecer

    private static final int SPIRAL_ARMS = 20;
    private static final int DISC_TICKS = 8; // lo que tarda en cerrarse o abrirse
    private static final double DISC_RADIUS = 1.5D;
    private static final double TRAVEL_RADIUS = 0.6D;
    private static final DustParticleOptions GRAY = EyeFx.dust(0x6E6E72, 0.9F);
    private static final DustParticleOptions PALE = EyeFx.dust(0xD5D5D8, 0.8F);
    private static final DustParticleOptions RIM = EyeFx.dust(0x2C2C30, 0.8F);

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
        // Un solo disparo del salto, lo provoque el fin del vuelo o un choque antes de tiempo.
        java.util.concurrent.atomic.AtomicBoolean shifted = new java.util.concurrent.atomic.AtomicBoolean();
        NinjaProjectile rift = NinjaProjectile.create(level, caster)
                .withoutItem()
                .withGravity(0.0)
                .withLifetime(TRAVEL_TICKS)
                .withFlightTick(projectile -> travel(caster, projectile, shifted))
                .withImpactCallback((projectile, hit) -> shiftOnce(caster, projectile.position(), shifted));
        rift.launch(caster.getLookAngle(), PROJECTILE_SPEED);
        level.addFreshEntity(rift);
    }

    /**
     * Estela mientras viaja y, en el <b>ultimo tick</b> de vuelo, arrastra al lanzador. Se hace aqui porque
     * {@link NinjaProjectile} solo descarta al expirar (no tiene callback de expiracion, a diferencia del ancla).
     */
    private static void travel(ServerPlayer caster, NinjaProjectile rift,
            java.util.concurrent.atomic.AtomicBoolean shifted) {
        if (!(rift.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 pos = rift.position();
        if (rift.tickCount > 2) { // recien salido taparia la vista de quien lanza
            drawSpiral(level, rift.getBoundingBox().getCenter(), rift.getDeltaMovement(), TRAVEL_RADIUS, viewer -> true);
        }
        if (rift.tickCount >= TRAVEL_TICKS - 1) {
            shiftOnce(caster, pos, shifted);
        }
    }

    /** Ejecuta el salto una sola vez (fin de vuelo o choque, lo que ocurra antes). */
    private static void shiftOnce(ServerPlayer caster, Vec3 destination,
            java.util.concurrent.atomic.AtomicBoolean shifted) {
        if (shifted.compareAndSet(false, true)) {
            shift(caster, destination);
        }
    }

    /** Reaparece al lanzador donde llego la grieta, con caida suave. */
    private static void shift(ServerPlayer caster, Vec3 destination) {
        if (!(caster.level() instanceof ServerLevel level) || caster.isRemoved()) {
            return;
        }
        drawPortal(level, caster, caster.position().add(0.0D, 1.0D, 0.0D), true);
        caster.teleportTo(destination.x, destination.y, destination.z);
        caster.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, SLOW_FALLING_TICKS, 1, true, false));
        drawPortal(level, caster, destination.add(0.0D, 1.0D, 0.0D), false);
        level.playSound(null, caster.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8f, 1.2f);
    }

    /** El disco de la salida se cierra y el de la llegada se abre. Cada cual lo ve de frente: de canto no se veria. */
    private static void drawPortal(ServerLevel level, ServerPlayer caster, Vec3 center, boolean closing) {
        EyeFx.overTicks(level, caster, DISC_TICKS, step -> {
            if (step % 2 == 0) {
                return; // son muchas particulas: un tick si y otro no
            }
            double radius = DISC_RADIUS * (closing ? DISC_TICKS + 1 - step : step) / DISC_TICKS;
            for (ServerPlayer viewer : level.players()) {
                drawSpiral(level, center, viewer.getEyePosition().subtract(center), radius, other -> other == viewer);
            }
        });
    }

    /** Disco casi lleno de trazos curvos y finos, claro en el centro y con el borde oscuro y rasgado (DJT-365). */
    private static void drawSpiral(ServerLevel level, Vec3 center, Vec3 axis, double radius, Predicate<ServerPlayer> audience) {
        int points = (int) Math.ceil(radius * 9.0D);
        for (int arm = 0; arm < SPIRAL_ARMS; arm++) {
            for (int i = 1; i <= points; i++) {
                double out = (double) i / points;
                double angle = Math.PI * 2.0D * arm / SPIRAL_ARMS + out * 2.2D;
                boolean rim = i == points;
                double reach = rim ? radius * (0.95D + level.random.nextDouble() * 0.2D) : out * radius;
                EyeFx.show(level, rim ? RIM : out < 0.3D || arm % 3 == 0 ? PALE : GRAY,
                        EyeFx.around(center, axis, angle, reach), Vec3.ZERO, audience);
            }
        }
    }
}

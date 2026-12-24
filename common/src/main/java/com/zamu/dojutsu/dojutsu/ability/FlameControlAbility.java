package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.dojutsu.EyeFx;
import com.zamu.dojutsu.entity.NinjaProjectile;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Control de llama (Mangekyo Sharingan de Sasuke): la llama negra le obedece y se apaga ({@code sasuke/extinguish}).
 *
 * <p>Al lanzarla se la quita a si mismo; luego una onda recorre la zona y, a 3 bloques, se la quita a cualquiera, la haya
 * puesto quien la haya puesto. El mod apaga ademas el fuego normal, de criaturas y de bloques: el usuario quiso
 * conservarlo (DJT-371).
 *
 * <p>20 de chakra y 10 de fatiga, <b>solo si apaga algo</b>, y una vez por lanzamiento; 100 ticks de espera entonces, 10 si no.
 */
public final class FlameControlAbility implements EyeAbility {

    static final String ID = "flame_control";

    private static final int CHAKRA_COST = 20;
    private static final int STRAIN_COST = 10;
    private static final int COOLDOWN_TICKS = 100; // mangekyo_time 100

    private static final int PROJECTILE_LIFETIME = 40;
    private static final float PROJECTILE_SPEED = 1.5f;
    private static final double EXTINGUISH_RADIUS = 3.0; // distance 0..3 del run

    private static final DustParticleOptions BLACK = EyeFx.dust(0x0D0D0D, 0.9F);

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
    public boolean paysOnHit() {
        return true;
    }

    @Override
    public void execute(EyeAbilityContext context) {
        ServerPlayer caster = context.caster();
        ServerLevel level = context.level();
        Wave wave = new Wave(caster);
        if (BlackFlameService.isBurning(caster) && wave.pay(level)) {
            BlackFlameService.extinguish(caster); // extinguish/run: primero, a uno mismo
        }
        NinjaProjectile flight = NinjaProjectile.create(level, caster)
                .withoutItem()
                .withGravity(0.0)
                .withThroughEntities(true) // el original no se para en las criaturas
                .withLifetime(PROJECTILE_LIFETIME)
                .withFlightTick(wave::tick);
        flight.launch(caster.getLookAngle(), PROJECTILE_SPEED);
        level.addFreshEntity(flight);
    }

    /** Una onda en vuelo: cobra la primera vez que apaga algo. */
    private final class Wave {

        private final ServerPlayer caster;
        private boolean paid;

        private Wave(ServerPlayer caster) {
            this.caster = caster;
        }

        private boolean pay(ServerLevel level) {
            if (!paid && EyeAbilityService.charge(caster, ID, FlameControlAbility.this)) {
                paid = true;
                level.playSound(null, caster.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.8f, 0.6f);
            }
            return paid;
        }

        private void tick(NinjaProjectile flight) {
            if (!(flight.level() instanceof ServerLevel level) || caster.isRemoved()) {
                flight.discard();
                return;
            }
            Vec3 pos = flight.position();
            List<LivingEntity> burning = level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(EXTINGUISH_RADIUS),
                    e -> e.getRemainingFireTicks() > 0 || BlackFlameService.isBurning(e));
            List<BlockPos> fires = fireBlocks(level, pos);
            if (!(burning.isEmpty() && fires.isEmpty())) {
                if (!pay(level)) {
                    flight.discard();
                    return;
                }
                for (LivingEntity target : burning) {
                    target.clearFire();
                    BlackFlameService.extinguish(target);
                }
                fires.forEach(fire -> level.removeBlock(fire, false));
            }
            drawWave(level, flight);
        }
    }

    private static List<BlockPos> fireBlocks(ServerLevel level, Vec3 center) {
        int radius = (int) EXTINGUISH_RADIUS;
        BlockPos origin = BlockPos.containing(center);
        List<BlockPos> fires = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-radius, -radius, -radius), origin.offset(radius, radius, radius))) {
            if (level.getBlockState(pos).is(BlockTags.FIRE)) {
                fires.add(pos.immutable());
            }
        }
        return fires;
    }

    /** Una onda negra y fina, curvada hacia atras (DJT-359): es la llama negra, no agua ni viento. */
    private static void drawWave(ServerLevel level, NinjaProjectile wave) {
        Vec3 center = wave.getBoundingBox().getCenter();
        Vec3 flight = wave.getDeltaMovement();
        for (int i = -8; i <= 8; i++) {
            double bend = i / 8.0D;
            EyeFx.show(level, BLACK, EyeFx.around(center, flight, 0.0D, bend * 1.8D)
                    .subtract(flight.scale(bend * bend * 0.8D)));
        }
    }
}

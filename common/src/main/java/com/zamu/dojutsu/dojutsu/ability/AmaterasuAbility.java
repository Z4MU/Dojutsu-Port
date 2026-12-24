package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.domain.eye.BlackFlameGaze;
import com.zamu.dojutsu.entity.AbilityAnchor;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Amaterasu (Mangekyo Sharingan de Itachi y Sasuke). La mirada avanza sin verse y prende a <b>todos</b> los que tenga a 3
 * bloques; la llama se les queda pegada ({@link BlackFlameService}).
 *
 * <p>Valores de {@code sharingan/mangekyo/sasuke}: 40 de chakra y 10 de fatiga, que se cobran <b>solo si prende a
 * alguien</b>; 100 ticks de espera entonces, 10 si falla. Los bloques y el agua paran la mirada, no a quien ya arde. Hasta
 * DJT-369 era una zona fija en el suelo con fuego naranja, que no es del original.
 */
public final class AmaterasuAbility implements EyeAbility {

    static final String ID = "amaterasu";

    private static final int CHAKRA_COST = 40;
    private static final int STRAIN_COST = 10;
    private static final int COOLDOWN_TICKS = 100;   // sasuke/cost: d.amat_cd 100 (DJT-366)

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
        Vec3 look = caster.getLookAngle();
        Gaze gaze = new Gaze(caster, look);
        context.level().addFreshEntity(AbilityAnchor.create(context.level(), caster, BlackFlameGaze.LIFETIME_TICKS + 1)
                .at(caster.getEyePosition().add(look.scale(BlackFlameGaze.START_BLOCKS)))
                .withTickCallback(gaze::tick));
    }

    /** Una mirada en marcha. */
    private final class Gaze {

        private final ServerPlayer caster;
        private final Vec3 step;
        private boolean paid;

        private Gaze(ServerPlayer caster, Vec3 look) {
            this.caster = caster;
            this.step = look.scale(BlackFlameGaze.STEP_BLOCKS);
        }

        private void tick(AbilityAnchor eye) {
            ServerLevel level = (ServerLevel) eye.level();
            if (!caster.isAlive() || caster.isRemoved() || caster.level() != level) {
                eye.discard();
                return;
            }
            boolean stopped = advance(level, eye);
            if (!burnAround(level, eye.position()) || stopped) {
                eye.discard();
            }
        }

        /** Mueve la mirada lo de este tick; {@code true} si algo la ha parado. */
        private boolean advance(ServerLevel level, AbilityAnchor eye) {
            for (int i = 0; i < BlackFlameGaze.steps(eye.tickCount); i++) {
                Vec3 next = eye.position().add(step);
                if (stops(level, next)) {
                    return true;
                }
                eye.setPos(next);
            }
            return false;
        }

        /** Prende a quien tenga cerca. {@code false} si no queda chakra para pagarlo. */
        private boolean burnAround(ServerLevel level, Vec3 at) {
            List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(at, at).inflate(BlackFlameGaze.RADIUS), target -> canBurn(caster, target)
                            && target.getBoundingBox().distanceToSqr(at) <= BlackFlameGaze.RADIUS * BlackFlameGaze.RADIUS);
            if (targets.isEmpty()) {
                return true;
            }
            if (!paid && !EyeAbilityService.charge(caster, ID, AmaterasuAbility.this)) {
                return false;
            }
            paid = true;
            targets.forEach(target -> BlackFlameService.ignite(caster, target));
            return true;
        }
    }

    /** Lo que no deja pasar la mirada: un bloque con cuerpo, o el agua ({@code #dojutsu:waters}). */
    private static boolean stops(ServerLevel level, Vec3 at) {
        BlockPos pos = BlockPos.containing(at);
        BlockState state = level.getBlockState(pos);
        return state.getFluidState().is(FluidTags.WATER) || !state.getCollisionShape(level, pos).isEmpty();
    }

    private static boolean canBurn(ServerPlayer caster, LivingEntity target) {
        return target != caster && target.isAlive() && !target.isSpectator() && !(target instanceof ArmorStand)
                && !BlackFlameService.isBurning(target)
                && !(target instanceof Player player && !caster.canHarmPlayer(player));
    }
}

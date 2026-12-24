package com.zamu.dojutsu.jutsu.effect;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.zamu.dojutsu.core.ServerTickDispatcher;
import com.zamu.dojutsu.jutsu.JutsuEntry;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/**
 * Familia TUNNEL (F11/DJT-337): cava un hueco de 3x3 hacia donde se mira y suelta los bloques. Es {@code tunnelling}, que en
 * el porte teletransportaba. Sin modelo: grietas y trozos de los propios bloques.
 *
 * <p>Parametros: {@code tiers} [{ {@code affinity}, {@code depth} }], la profundidad segun la afinidad.
 *
 * <p>Decisiones del usuario que se apartan del datapack: no rompe lo irrompible ni lo que guarda cosas dentro, y empieza a
 * ras de los pies.
 */
public final class TunnelEffect implements JutsuEffect {

    /** Las grietas van por id de quien rompe, uno por bloque; negativos para no pisar a ninguna entidad. */
    private static final AtomicInteger NEXT_CRACK_ID = new AtomicInteger(-1);

    private static final int CHIPS = 12;
    private static final int THROWN_CHIPS = 4;

    /** Desde que afinidad y cuantos bloques de fondo. */
    record Tier(int affinity, int depth) {
    }

    /** Parametros de la familia (puro y testeable). */
    record Params(List<Tier> tiers, EffectSfx sfx) {

        static Params parse(JsonObject json) {
            List<Tier> tiers = new ArrayList<>();
            for (JsonElement element : GsonHelper.getAsJsonArray(json, "tiers")) {
                JsonObject tier = element.getAsJsonObject();
                tiers.add(new Tier(GsonHelper.getAsInt(tier, "affinity", 0), Math.max(1, GsonHelper.getAsInt(tier, "depth"))));
            }
            return new Params(List.copyOf(tiers), EffectSfx.parse(json));
        }

        int depthFor(int affinity) {
            return tiers.stream().filter(tier -> affinity >= tier.affinity()).mapToInt(Tier::depth).max().orElse(1);
        }
    }

    @Override
    public void apply(ServerLevel level, LivingEntity caster, JutsuEntry jutsu) {
        Params params = Params.parse(jutsu.effectParams().getAsJsonObject());
        params.sfx().play(level, caster.getX(), caster.getY(), caster.getZ());
        Direction facing = caster.getDirection();
        Direction heading = TunnelShape.heading(caster.getXRot(), facing);
        int depth = params.depthFor(CasterAffinity.of(level, caster, jutsu).orElse(0));
        new Dig(level, caster, heading, TunnelShape.cells(caster.blockPosition(), heading, facing, depth), depth).step(0);
    }

    /** Un tunel a medio hacer. */
    private record Dig(ServerLevel level, LivingEntity caster, Direction heading, List<TunnelShape> cells, int depth,
            Map<BlockPos, Integer> cracks) {

        Dig(ServerLevel level, LivingEntity caster, Direction heading, List<TunnelShape> cells, int depth) {
            this(level, caster, heading, cells, depth, new HashMap<>());
        }

        void step(int tick) {
            boolean sounded = false;
            for (TunnelShape cell : cells) {
                BlockState state = level.isLoaded(cell.pos()) ? level.getBlockState(cell.pos()) : null;
                boolean solid = state != null && canDig(cell.pos(), state);
                int stage = solid ? cell.crackStage(tick) : -1;
                if (stage >= 0) {
                    level.destroyBlockProgress(cracks.computeIfAbsent(cell.pos(), pos -> NEXT_CRACK_ID.getAndDecrement()),
                            cell.pos(), stage);
                } else if (cracks.containsKey(cell.pos())) {
                    level.destroyBlockProgress(cracks.remove(cell.pos()), cell.pos(), -1);
                }
                if (solid && tick == cell.breakTick()) {
                    if (!sounded) {
                        SoundType sound = state.getSoundType();
                        level.playSound(null, cell.pos(), sound.getBreakSound(), SoundSource.BLOCKS,
                                (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
                        sounded = true;
                    }
                    remove(cell.pos(), state);
                }
            }
            if (tick < TunnelShape.lastTick(depth)) {
                ServerTickDispatcher.get().scheduler().schedule(1, () -> step(tick + 1));
            } else {
                dust();
            }
        }

        private boolean canDig(BlockPos pos, BlockState state) {
            return !state.isAir() && !(state.getBlock() instanceof LiquidBlock) && state.getDestroySpeed(level, pos) >= 0.0F
                    && !state.hasBlockEntity() && !(caster instanceof Player player && !level.mayInteract(player, pos));
        }

        /** Como {@code Level.destroyBlock}, pero sin su sonido: serian nueve a la vez. */
        private void remove(BlockPos pos, BlockState state) {
            Block.dropResources(state, level, pos, null, caster, ItemStack.EMPTY);
            level.setBlock(pos, level.getFluidState(pos).createLegacyBlock(), Block.UPDATE_ALL);
            level.gameEvent(GameEvent.BLOCK_DESTROY, pos, GameEvent.Context.of(caster, state));
            BlockParticleOption chips = new BlockParticleOption(ParticleTypes.BLOCK, state);
            Vec3 center = Vec3.atCenterOf(pos);
            level.sendParticles(chips, center.x, center.y, center.z, CHIPS, 0.3D, 0.3D, 0.3D, 0.05D);
            for (int i = 0; i < THROWN_CHIPS; i++) { // cantidad 0: el resto es la velocidad
                level.sendParticles(chips, center.x + jitter(), center.y + jitter(), center.z + jitter(), 0,
                        heading.getStepX(), heading.getStepY(), heading.getStepZ(), 0.25D);
            }
        }

        private double jitter() {
            return (level.random.nextDouble() - 0.5D) * 0.8D;
        }

        /** Una bocanada por el borde de la boca, hacia fuera. */
        private void dust() {
            Vec3 out = Vec3.atLowerCornerOf(heading.getOpposite().getNormal());
            BlockPos middle = cells.get(4).pos(); // el centro de la primera capa
            for (TunnelShape cell : cells.subList(0, 9)) {
                if (cell.pos().equals(middle)) {
                    continue;
                }
                Vec3 rim = Vec3.atCenterOf(cell.pos()).add(out.scale(0.6D));
                level.sendParticles(ParticleTypes.POOF, rim.x, rim.y, rim.z, 5, 0.3D, 0.3D, 0.3D, 0.02D);
            }
        }
    }
}

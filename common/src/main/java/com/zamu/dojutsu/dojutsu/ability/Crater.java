package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.core.ServerTickDispatcher;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * El crater del Shinra Tensei grande (DJT-503), que se abre con la onda. No suelta bloques.
 *
 * <p>Lo que <b>no</b> hace: nada si {@code mobGriefing} esta apagada; ni toca lo irrompible, lo que aguanta explosiones ni lo que
 * guarda algo, ni lo que tenga al lado; ni abre paso al agua o a la lava; ni quita el ultimo bloque firme de una columna, asi
 * que no agujerea el techo de una cueva ni una isla; ni levanta tierra donde haya alguien.
 */
final class Crater {

    /** Hasta cuanto por encima o por debajo de los pies de quien lanza se busca el suelo. */
    private static final int SEARCH = 4;

    /** Lo que resiste una obsidiana es 1200; la piedra, 6. */
    private static final float TOO_HARD = 100.0F;

    private final ServerLevel level;
    private final ServerPlayer caster;
    /** Las columnas de las que se ha quitado algo, a la altura de los pies de quien lanza. */
    private final Set<BlockPos> dug = new HashSet<>();

    private Crater(ServerLevel level, ServerPlayer caster) {
        this.level = level;
        this.caster = caster;
    }

    /** Lo abre alrededor de quien lanza, a {@code blocksPerTick} desde el centro. */
    static void open(ServerLevel level, ServerPlayer caster, double blocksPerTick) {
        if (!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING) || !caster.mayBuild()) {
            return;
        }
        Crater crater = new Crater(level, caster);
        BlockPos feet = caster.blockPosition();
        if (crater.ground(feet) == null) {
            return; // en el aire, lejos del suelo
        }
        List<List<Runnable>> byTick = new ArrayList<>();
        for (int dx = -CraterShape.REACH; dx <= CraterShape.REACH; dx++) {
            for (int dz = -CraterShape.REACH; dz <= CraterShape.REACH; dz++) {
                int[] inward = CraterShape.inward(dx, dz);
                BlockPos beside = feet.offset(inward[0], 0, inward[1]);
                BlockPos column = feet.offset(dx, 0, dz);
                int depth = CraterShape.depth(dx, dz);
                int rim = CraterShape.rim(dx, dz);
                BlockPos top = depth + rim == 0 ? null : crater.ground(column);
                if (top == null) {
                    continue;
                }
                int tick = 1 + (int) (Math.hypot(dx, dz) / blocksPerTick);
                while (byTick.size() <= tick) {
                    byTick.add(new ArrayList<>());
                }
                if (depth > 0) {
                    byTick.get(tick).add(0, () -> crater.dig(column, top, depth)); // antes que los bordes de ese mismo tick
                } else {
                    byTick.get(tick).add(() -> crater.raise(beside, top, rim));
                }
            }
        }
        for (int tick = 1; tick < byTick.size(); tick++) {
            List<Runnable> columns = byTick.get(tick);
            ServerTickDispatcher.get().scheduler().schedule(tick, () -> columns.forEach(Runnable::run));
        }
    }

    /** El bloque de arriba del suelo de esa columna, o {@code null} si no lo hay cerca: un precipicio, un muro o una casa. */
    private BlockPos ground(BlockPos column) {
        if (!level.isLoaded(column) || !isOpen(column.above(SEARCH))) {
            return null;
        }
        for (int dy = SEARCH - 1; dy >= -SEARCH; dy--) {
            if (!isOpen(column.above(dy))) {
                // por encima de sus pies, solo una cuesta: el muro o el tejado de una casa se dejan enteros
                return dy < 0 || isCommon(level.getBlockState(column.above(dy))) ? column.above(dy) : null;
            }
        }
        return null;
    }

    /** Se puede estar ahi: aire, hierba, hojas. */
    private boolean isOpen(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(BlockTags.LEAVES) || state.getCollisionShape(level, pos).isEmpty();
    }

    private void dig(BlockPos column, BlockPos top, int depth) {
        for (int i = 0; i < depth; i++) {
            BlockPos pos = top.below(i);
            if (!canDig(pos) || !isFirm(pos.below())) {
                return;
            }
            if (i == 0) {
                clearPlants(pos.above());
            }
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            dug.add(column);
        }
    }

    /** Lo que crece encima, de arriba abajo para que no se suelte. */
    private void clearPlants(BlockPos pos) {
        for (int up = 1; up >= 0; up--) {
            BlockState state = level.getBlockState(pos.above(up));
            if (!state.isAir() && !state.is(BlockTags.LEAVES) && state.getDestroySpeed(level, pos.above(up)) >= 0.0F && isOpen(pos.above(up))) {
                level.setBlock(pos.above(up), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
    }

    private boolean canDig(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || !state.getFluidState().isEmpty() || state.getDestroySpeed(level, pos) < 0.0F
                || state.getBlock().getExplosionResistance() >= TOO_HARD || state.hasBlockEntity() || !level.mayInteract(caster, pos)) {
            return false;
        }
        for (Direction side : Direction.values()) {
            BlockState beside = level.getBlockState(pos.relative(side));
            if (beside.hasBlockEntity() || !beside.getFluidState().isEmpty()) {
                return false; // un cofre, un cartel apoyado, agua o lava
            }
        }
        return true;
    }

    /** Aguanta a quien caiga encima, tambien si es arena sobre un hueco. */
    private boolean isFirm(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isFaceSturdy(level, pos, Direction.UP)
                && (!(state.getBlock() instanceof FallingBlock) || level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP));
    }

    /** La punta de un petalo, solo si se ha cavado justo a su lado, hacia el centro (sin crater no hay borde): tierra de ahi mismo, solo de la comun, y nunca donde haya alguien. */
    private void raise(BlockPos beside, BlockPos top, int height) {
        BlockState state = level.getBlockState(top);
        if (!dug.contains(beside) || !isCommon(state) || !isFirm(top)) {
            return;
        }
        BlockState earth = state.is(BlockTags.DIRT) ? Blocks.DIRT.defaultBlockState() : state;
        for (int up = 1; up <= height; up++) {
            BlockPos pos = top.above(up);
            BlockState there = level.getBlockState(pos);
            if (!there.canBeReplaced() || there.hasBlockEntity() || !there.getFluidState().isEmpty() || !level.mayInteract(caster, pos)
                    || !level.isUnobstructed(earth, pos, CollisionContext.empty())) {
                return;
            }
            level.setBlock(pos, earth, Block.UPDATE_ALL);
        }
    }

    /** Nada que valga: si no, se copiarian bloques de diamante. */
    private static boolean isCommon(BlockState state) {
        return state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(BlockTags.BASE_STONE_OVERWORLD)
                || state.is(BlockTags.BASE_STONE_NETHER) || state.is(BlockTags.TERRACOTTA) || state.is(Blocks.GRAVEL) || state.is(Blocks.END_STONE);
    }
}

package com.zamu.dojutsu.jutsu.effect;

import com.google.gson.JsonObject;
import com.zamu.dojutsu.core.ServerTickDispatcher;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Una construccion que sube del suelo capa a capa (F11/DJT-401), como la cupula de Ice Rock Dome. No rompe nada: rellena el hueco
 * que haya. Se aparta del datapack, que vaciaba el sitio entero, a peticion del usuario.
 *
 * <p>{@code "cells"} en una {@code structure}: {@code shape} (ver {@link CellShape#byName}) · {@code plate} (bloque de las placas;
 * sin el, todo es del {@code block} de la tecnica) · {@code riseTicks} (def. 12, lo que tarda en estar entera).
 */
record CellStructure(CellShape shape, Optional<String> plate, int riseTicks) {

    /** Cuanto baja la primera capa donde el terreno cae, para no dejar un hueco por debajo. */
    private static final int MAX_FOOTING = 3;

    static Optional<CellStructure> parse(JsonObject params) {
        if (!params.has("cells")) {
            return Optional.empty();
        }
        JsonObject json = GsonHelper.getAsJsonObject(params, "cells");
        return Optional.of(new CellStructure(CellShape.byName(GsonHelper.getAsString(json, "shape")),
                Optional.ofNullable(GsonHelper.getAsString(json, "plate", null)),
                Math.max(1, GsonHelper.getAsInt(json, "riseTicks", 12))));
    }

    /** @param center la casilla del centro, a ras de suelo */
    void raise(ServerLevel level, BlockPos center, Block frame) {
        BlockState frameState = frame.defaultBlockState();
        BlockState plateState = plate.map(id -> StructureEffect.blockOf(id, frame)).orElse(frame).defaultBlockState();
        for (int y = 0; y < shape.layers(); y++) {
            int layer = y;
            ServerTickDispatcher.get().scheduler().schedule(shape.layerTick(y, riseTicks),
                    () -> raiseLayer(level, center, layer, frameState, plateState));
        }
    }

    private void raiseLayer(ServerLevel level, BlockPos center, int layer, BlockState frame, BlockState plate) {
        boolean any = false;
        for (CellShape.Cell cell : shape.layer(layer)) {
            BlockPos pos = center.offset(cell.x(), cell.y(), cell.z());
            int footing = layer == 0 ? MAX_FOOTING : 0;
            for (int down = 0; down <= footing && hasRoom(level, pos.below(down)); down++) {
                any |= place(level, pos.below(down), cell.plate() ? plate : frame);
            }
        }
        if (any) {
            SoundType sound = frame.getSoundType();
            level.playSound(null, center.above(layer), sound.getPlaceSound(), SoundSource.PLAYERS, 0.7F,
                    sound.getPitch() * (0.8F + 0.08F * layer));
        }
    }

    private static boolean place(ServerLevel level, BlockPos pos, BlockState state) {
        if (!level.getEntitiesOfClass(LivingEntity.class, new AABB(pos), entity -> !entity.isSpectator()).isEmpty()) {
            return false;
        }
        BlockState old = level.getBlockState(pos);
        Block.dropResources(old, level, pos); // una flor no se pierde
        level.setBlockAndUpdate(pos, state);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5D, pos.getY() + 0.5D,
                pos.getZ() + 0.5D, 2, 0.4D, 0.4D, 0.4D, 0.02D);
        return true;
    }

    /** Aire, liquidos y lo que el juego deja tapar. Las flores y las algas no entran ahi, y dejarian agujeros en la pared. */
    private static boolean hasRoom(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos) || level.isOutsideBuildHeight(pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        return state.canBeReplaced() || state.is(BlockTags.SMALL_FLOWERS)
                || state.is(BlockTags.TALL_FLOWERS) || state.is(Blocks.KELP) || state.is(Blocks.KELP_PLANT);
    }
}

package com.zamu.dojutsu.jutsu.effect;

import com.google.gson.JsonObject;
import com.zamu.dojutsu.core.ServerTickDispatcher;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Una construccion que sube del suelo capa a capa (F11/DJT-401), como la cupula de Ice Rock Dome. No rompe nada: rellena el hueco
 * que haya. Se aparta del datapack, que vaciaba el sitio entero, a peticion del usuario.
 *
 * <p>{@code "cells"} en una {@code structure}: {@code shape} (ver {@link CellShape#byName}) · {@code plate} (bloque de las placas;
 * sin el, todo es del {@code block} de la tecnica) · {@code riseTicks} (def. 12, lo que tarda en estar entera) ·
 * {@code targetRange} (DJT-402, sale bajo el ser vivo mas cercano a esos bloques y lo deja dentro; sin nadie no se lanza. Def. 0,
 * donde esta quien lanza).
 */
record CellStructure(CellShape shape, Optional<String> plate, int riseTicks, double targetRange) {

    /** Lentitud VII: ya no anda. */
    private static final int HOLD_AMPLIFIER = 6;

    /** Cuanto baja la primera capa donde el terreno cae, para no dejar un hueco por debajo. */
    private static final int MAX_FOOTING = 3;

    static Optional<CellStructure> parse(JsonObject params) {
        if (!params.has("cells")) {
            return Optional.empty();
        }
        JsonObject json = GsonHelper.getAsJsonObject(params, "cells");
        return Optional.of(new CellStructure(CellShape.byName(GsonHelper.getAsString(json, "shape")),
                Optional.ofNullable(GsonHelper.getAsString(json, "plate", null)),
                Math.max(1, GsonHelper.getAsInt(json, "riseTicks", 12)),
                GsonHelper.getAsDouble(json, "targetRange", 0.0D)));
    }

    boolean needsTarget() {
        return targetRange > 0.0D;
    }

    /** Bajo la victima, sujetandola mientras sube. */
    void raiseUnder(ServerLevel level, LivingEntity victim, Block frame) {
        BlockPos feet = feetOf(victim);
        victim.stopRiding();
        victim.teleportTo(feet.getX() + 0.5D, victim.getY(), feet.getZ() + 0.5D);
        victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, riseTicks, HOLD_AMPLIFIER, true, false));
        raise(level, feet, frame, victim);
    }

    /** +0.2: sobre tierra de cultivo o arena de almas, los pies quedan un poco por debajo del bloque. */
    static BlockPos feetOf(LivingEntity entity) {
        return BlockPos.containing(entity.getX(), entity.getY() + 0.2D, entity.getZ());
    }

    /**
     * @param center la casilla del centro, a ras de suelo
     * @param buried a quien si se le ponen bloques encima, o null: a nadie
     */
    void raise(ServerLevel level, BlockPos center, Block frame, LivingEntity buried) {
        BlockState frameState = frame.defaultBlockState();
        BlockState plateState = plate.map(id -> StructureEffect.blockOf(id, frame)).orElse(frame).defaultBlockState();
        int layers = layersUnderCeiling(level, center);
        for (int y = 0; y < layers; y++) {
            int layer = y;
            ServerTickDispatcher.get().scheduler().schedule(shape.layerTick(y, riseTicks),
                    () -> raiseLayer(level, center, layer, frameState, plateState, buried));
        }
    }

    /** Hasta el techo que haya sobre el centro: mas arriba saldria en el piso de encima. La casilla de los pies puede ser una losa. */
    private int layersUnderCeiling(ServerLevel level, BlockPos center) {
        int layers = 1;
        while (layers < shape.layers() && !isCeiling(level, center.above(layers))) {
            layers++;
        }
        return layers;
    }

    /** Lo que tapa la casilla entera; una escalera de mano o una antorcha no son techo. */
    private static boolean isCeiling(ServerLevel level, BlockPos pos) {
        VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
        return Block.isFaceFull(shape, Direction.DOWN) || Block.isFaceFull(shape, Direction.UP);
    }

    private void raiseLayer(ServerLevel level, BlockPos center, int layer, BlockState frame, BlockState plate,
            LivingEntity buried) {
        boolean any = false;
        for (CellShape.Cell cell : shape.layer(layer)) {
            BlockPos pos = center.offset(cell.x(), cell.y(), cell.z());
            int footing = layer == 0 ? MAX_FOOTING : 0;
            for (int down = 0; down <= footing && hasRoom(level, pos.below(down)); down++) {
                any |= place(level, pos.below(down), cell.plate() ? plate : frame, buried);
            }
        }
        if (any) {
            SoundType sound = frame.getSoundType();
            level.playSound(null, center.above(layer), sound.getPlaceSound(), SoundSource.PLAYERS, 0.7F,
                    sound.getPitch() * (0.8F + 0.08F * layer));
        }
    }

    private static boolean place(ServerLevel level, BlockPos pos, BlockState state, LivingEntity buried) {
        if (!level.getEntitiesOfClass(LivingEntity.class, new AABB(pos),
                entity -> entity != buried && !entity.isSpectator()).isEmpty()) {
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

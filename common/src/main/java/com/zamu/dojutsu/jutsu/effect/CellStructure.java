package com.zamu.dojutsu.jutsu.effect;

import com.google.gson.JsonObject;
import com.zamu.dojutsu.core.ServerTickDispatcher;
import com.zamu.dojutsu.world.JutsuIceBlock;
import com.zamu.dojutsu.world.JutsuIceBlockEntity;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Una construccion que sube del suelo capa a capa (F11/DJT-401), como la cupula de Ice Rock Dome. No rompe nada: rellena el hueco
 * que haya. Se aparta del datapack, que vaciaba el sitio entero, a peticion del usuario.
 *
 * <p>{@code "cells"} en una {@code structure}: {@code shape} (ver {@link CellShape#byName}) · {@code plate} (bloque de las placas;
 * sin el, todo es del {@code block} de la tecnica) · {@code riseTicks} (def. 12, lo que tarda en estar entera) ·
 * {@code targetRange} (DJT-402, sale bajo el ser vivo mas cercano a esos bloques y lo deja dentro; sin nadie no se lanza. Def. 0,
 * donde esta quien lanza) · {@code aimed} (DJT-412, bajo aquel a quien se mira y no bajo el mas cercano; def. false) ·
 * {@code model} (DJT-407, un modelo que sube primero: los bloques salen todos juntos en
 * {@code riseTicks}, al romperse el; ver {@link CellModel}) · {@code meltTicks} (DJT-414, con un {@link JutsuIceBlock}: cuando se
 * derrite, de arriba abajo; def. 0, nunca).
 */
record CellStructure(CellShape shape, Optional<String> plate, int riseTicks, double targetRange, boolean aimed,
        Optional<CellModel> model, int meltTicks) {

    /** A quien este mas lejos no se le trae de vuelta: se ha teletransportado, no lo han empujado. */
    private static final double PULL_BACK = 3.0D;

    /** Cuanto baja la primera capa donde el terreno cae, para no dejar un hueco por debajo. */
    private static final int MAX_FOOTING = 3;

    /** Lo que tarda en empezar a derretirse una capa despues de la de encima. */
    private static final int MELT_LAYER_TICKS = 3;

    static Optional<CellStructure> parse(JsonObject params) {
        if (!params.has("cells")) {
            return Optional.empty();
        }
        JsonObject json = GsonHelper.getAsJsonObject(params, "cells");
        return Optional.of(new CellStructure(CellShape.byName(GsonHelper.getAsString(json, "shape")),
                Optional.ofNullable(GsonHelper.getAsString(json, "plate", null)),
                Math.max(1, GsonHelper.getAsInt(json, "riseTicks", 12)),
                GsonHelper.getAsDouble(json, "targetRange", 0.0D),
                GsonHelper.getAsBoolean(json, "aimed", false), CellModel.parse(json),
                Math.max(0, GsonHelper.getAsInt(json, "meltTicks", 0))));
    }

    boolean needsTarget() {
        return targetRange > 0.0D;
    }

    Optional<LivingEntity> target(ServerLevel level, LivingEntity caster) {
        return aimed ? AimedTarget.of(level, caster, targetRange) : NearestTarget.of(level, caster, targetRange);
    }

    /** Bajo la victima, sujetandola mientras sube. */
    void raiseUnder(ServerLevel level, String jutsuId, LivingEntity victim, Block frame) {
        BlockPos feet = feetOf(victim);
        Vec3 spot = new Vec3(feet.getX() + 0.5D, victim.getY(), feet.getZ() + 0.5D);
        pin(victim, spot);
        GroundedEffect.root(victim, riseTicks);
        if (model.isPresent()) {
            // Hasta que salen los bloques nada lo encierra, y un golpe o una corriente lo sacarian de ahi.
            ServerTickDispatcher.get().scheduler().schedule(riseTicks, () -> {
                if (victim.isAlive() && victim.level() == level && victim.position().distanceTo(spot) <= PULL_BACK) {
                    pin(victim, spot);
                }
            });
        }
        raise(level, jutsuId, feet, frame, victim);
    }

    private static void pin(LivingEntity victim, Vec3 spot) {
        victim.stopRiding();
        victim.teleportTo(spot.x, spot.y, spot.z);
        victim.setDeltaMovement(Vec3.ZERO);
    }

    /** +0.2: sobre tierra de cultivo o arena de almas, los pies quedan un poco por debajo del bloque. */
    static BlockPos feetOf(LivingEntity entity) {
        return BlockPos.containing(entity.getX(), entity.getY() + 0.2D, entity.getZ());
    }

    /**
     * @param center la casilla del centro, a ras de suelo
     * @param buried a quien si se le ponen bloques encima, o null: a nadie
     */
    void raise(ServerLevel level, String jutsuId, BlockPos center, Block frame, LivingEntity buried) {
        BlockState frameState = frame.defaultBlockState();
        BlockState plateState = plate.map(id -> StructureEffect.blockOf(id, frame)).orElse(frame).defaultBlockState();
        int layers = layersUnderCeiling(level, center);
        if (model.isPresent()) {
            CellModel rising = model.get();
            rising.rise(level, jutsuId, center, layers, riseTicks);
            playPlaced(level, center, frameState, 0);
            ServerTickDispatcher.get().scheduler().schedule(riseTicks, () -> {
                for (int y = 0; y < layers; y++) {
                    raiseLayer(level, center, y, frameState, plateState, buried);
                }
                if (!(frame instanceof JutsuIceBlock)) { // el hielo de jutsu es el mismo modelo, que se queda
                    rising.shatter(level, jutsuId, center, layers, frameState);
                }
            });
            return;
        }
        for (int y = 0; y < layers; y++) {
            int layer = y;
            ServerTickDispatcher.get().scheduler().schedule(shape.layerTick(y, riseTicks),
                    () -> {
                        if (raiseLayer(level, center, layer, frameState, plateState, buried)) {
                            playPlaced(level, center, frameState, layer);
                        }
                    });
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

    /** @return si ha puesto algun bloque */
    private boolean raiseLayer(ServerLevel level, BlockPos center, int layer, BlockState frame, BlockState plate,
            LivingEntity buried) {
        boolean any = false;
        for (CellShape.Cell cell : shape.layer(layer)) {
            BlockPos pos = center.offset(cell.x(), cell.y(), cell.z());
            int footing = layer == 0 ? MAX_FOOTING : 0;
            for (int down = 0; down <= footing && BlockFill.hasRoom(level, pos.below(down)); down++) {
                any |= place(level, pos.below(down), cell, cell.plate() ? plate : frame, buried);
            }
        }
        return any;
    }

    private boolean place(ServerLevel level, BlockPos pos, CellShape.Cell cell, BlockState state, LivingEntity buried) {
        if (!(state.getBlock() instanceof JutsuIceBlock)) {
            return BlockFill.place(level, pos, state, buried);
        }
        boolean placed = BlockFill.place(level, pos, state.setValue(JutsuIceBlock.PART, shape.cells().indexOf(cell)), buried);
        if (placed && meltTicks > 0 && level.getBlockEntity(pos) instanceof JutsuIceBlockEntity ice) {
            ice.meltAt(level.getGameTime() + meltTicks + (long) (shape.layers() - 1 - cell.y()) * MELT_LAYER_TICKS);
        }
        return placed;
    }

    private static void playPlaced(ServerLevel level, BlockPos center, BlockState frame, int layer) {
        SoundType sound = frame.getSoundType();
        level.playSound(null, center.above(layer), sound.getPlaceSound(), SoundSource.PLAYERS, 0.7F,
                sound.getPitch() * (0.8F + 0.08F * layer));
    }
}

package com.zamu.dojutsu.jutsu.effect;

import com.zamu.dojutsu.core.ServerTickDispatcher;
import com.zamu.dojutsu.entity.JutsuVisual;
import com.zamu.dojutsu.entity.NinjaProjectile;
import com.zamu.dojutsu.world.JutsuSpikesBlockEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * La fila de bloques que deja un proyectil a ras de suelo (F11/DJT-404), uno por casilla. Cada bloque se pone al salir de su casilla:
 * antes, el proyectil chocaria con el. Con un {@link TrailModel}, en cada casilla brota el modelo y los bloques salen todos al acabar
 * (DJT-409).
 */
final class BlockTrail {

    /** Lo que ha brotado en una casilla. */
    private record Sprout(BlockPos cell, float size, float yaw, JutsuVisual visual) {
    }

    private final ServerLevel level;
    private final BlockState block;
    private final Optional<TrailModel> model;
    private final String jutsuId;
    private final Vec3 origin;
    private final int lifetime;
    private final List<Sprout> sprouts = new ArrayList<>();
    private BlockPos last; // null: aun no ha pisado ninguna

    /** @param lifetime ticks que puede durar el proyectil: lo que brota no dura mas, aunque a el lo descarten sin acabar */
    BlockTrail(ServerLevel level, BlockState block, Optional<TrailModel> model, String jutsuId, Vec3 origin, int lifetime) {
        this.level = level;
        this.block = block;
        this.model = model;
        this.jutsuId = jutsuId;
        this.origin = origin;
        this.lifetime = lifetime;
    }

    void follow(NinjaProjectile projectile) {
        // +0.2: sobre tierra de cultivo o un cofre, los pies quedan un poco por debajo del bloque.
        BlockPos now = BlockPos.containing(projectile.getX(), projectile.getY() + 0.2D, projectile.getZ());
        if (now.equals(last)) {
            return;
        }
        if (model.isPresent()) {
            sprout(model.get(), now, projectile.getDeltaMovement());
        } else {
            placeLast();
        }
        last = now;
    }

    /** El proyectil ha acabado: salen los bloques que falten. */
    void finish() {
        if (model.isEmpty()) {
            placeLast();
            return;
        }
        List<Sprout> broken = new ArrayList<>(); // donde no cabe el bloque, se rompe; con hielo de jutsu, los demas se quedan
        for (int order = 0; order < sprouts.size(); order++) {
            Sprout sprout = sprouts.get(order);
            boolean stays = canHold(sprout.cell()) && BlockFill.place(level, sprout.cell(), block, null)
                    && level.getBlockEntity(sprout.cell()) instanceof JutsuSpikesBlockEntity spikes && keep(spikes, sprout, order);
            if (!stays) {
                broken.add(sprout);
            }
            sprout.visual().endIn(TrailModel.HOLD_TICKS);
        }
        ServerTickDispatcher.get().scheduler().schedule(TrailModel.HOLD_TICKS, () -> broken.forEach(this::shatter));
    }

    /** Los mismos picos, ya como bloque (DJT-416). Se derriten en el orden en que brotaron. */
    private boolean keep(JutsuSpikesBlockEntity spikes, Sprout sprout, int order) {
        TrailModel rising = model.orElseThrow();
        spikes.look(sprout.yaw(), rising.scale() * sprout.size(), rising.firstFrame(order));
        if (rising.meltTicks() > 0) {
            spikes.meltAt(level.getGameTime() + rising.meltTicks() + (long) order * CellStructure.MELT_LAYER_TICKS);
        }
        return true;
    }

    private void placeLast() {
        if (last != null && canHold(last) && BlockFill.place(level, last, block, null)) {
            playPlaced(last);
        }
    }

    /** Ni en el aire o sobre el agua, ni encima de un cofre, que no se podria abrir. */
    private boolean canHold(BlockPos cell) {
        return BlockFill.hasRoom(level, cell) && hasGround(cell) && !level.getBlockState(cell.below()).hasBlockEntity();
    }

    private boolean hasGround(BlockPos cell) {
        return hasCollision(cell.below());
    }

    private boolean hasCollision(BlockPos pos) {
        return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    private void sprout(TrailModel rising, BlockPos cell, Vec3 motion) {
        if (!canHold(cell)) {
            return;
        }
        Vec3 foot = Vec3.atBottomCenterOf(cell);
        Vec3 way = new Vec3(motion.x, 0.0D, motion.z).normalize();
        Vec3 side = new Vec3(way.z, 0.0D, -way.x);
        boolean wideGround = hasGround(BlockPos.containing(foot.add(side))) && hasGround(BlockPos.containing(foot.subtract(side)));
        int order = sprouts.size();
        float size = rising.size(foot.subtract(origin).horizontalDistance(), hasCollision(cell.above()) ? 1 : 2, wideGround);
        float yaw = TrailModel.yaw(way, order);
        sprouts.add(new Sprout(cell, size, yaw,
                rising.sprout(level, jutsuId, cell, size, yaw, order, lifetime + TrailModel.HOLD_TICKS)));
        // Por encima de donde saldra el bloque: los copos que quedan dentro de el se ven negros.
        if (awayFromCaster(foot)) {
            level.sendParticles(ParticleTypes.SNOWFLAKE, foot.x, foot.y + 1.3D + size * 0.5D, foot.z, 3, 0.35D, 0.2D, 0.35D, 0.02D);
        }
        playPlaced(cell);
    }

    private void shatter(Sprout sprout) {
        model.orElseThrow().shatter(level, jutsuId, sprout.cell(), sprout.size(), sprout.yaw());
        Vec3 foot = Vec3.atBottomCenterOf(sprout.cell());
        if (awayFromCaster(foot)) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, block), foot.x, foot.y + 1.5D, foot.z, 8,
                    0.4D, 0.2D, 0.4D, 0.1D);
        }
        SoundType sound = block.getSoundType();
        level.playSound(null, sprout.cell(), sound.getBreakSound(), SoundSource.PLAYERS, 0.5F,
                sound.getPitch() * (0.8F + level.random.nextFloat() * 0.2F));
    }

    /** Mas cerca, las particulas le saldrian en la cara a quien lanza. */
    private boolean awayFromCaster(Vec3 foot) {
        return foot.subtract(origin).horizontalDistance() > 2.5D;
    }

    private void playPlaced(BlockPos cell) {
        SoundType sound = block.getSoundType();
        level.playSound(null, cell, sound.getPlaceSound(), SoundSource.PLAYERS, 0.6F,
                sound.getPitch() * (0.9F + level.random.nextFloat() * 0.2F));
    }
}

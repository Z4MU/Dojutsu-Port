package com.zamu.dojutsu.jutsu.effect;

import com.zamu.dojutsu.entity.NinjaProjectile;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * La fila de bloques que deja un proyectil a ras de suelo (F11/DJT-404), uno por casilla. Cada bloque se pone al salir de su casilla:
 * antes, el proyectil chocaria con el.
 */
final class BlockTrail {

    private final ServerLevel level;
    private final BlockState block;
    private BlockPos last; // null: aun no ha pisado ninguna

    BlockTrail(ServerLevel level, BlockState block) {
        this.level = level;
        this.block = block;
    }

    void follow(NinjaProjectile projectile) {
        // +0.2: sobre tierra de cultivo o un cofre, los pies quedan un poco por debajo del bloque.
        BlockPos now = BlockPos.containing(projectile.getX(), projectile.getY() + 0.2D, projectile.getZ());
        if (!now.equals(last)) {
            finish();
            last = now;
        }
    }

    /** Pone el de la ultima casilla. Ni en el aire o sobre el agua, ni encima de un cofre, que no se podria abrir. */
    void finish() {
        if (last == null || !BlockFill.hasRoom(level, last)) {
            return;
        }
        BlockState ground = level.getBlockState(last.below());
        if (ground.getCollisionShape(level, last.below()).isEmpty() || ground.hasBlockEntity()) {
            return;
        }
        if (BlockFill.place(level, last, block, null)) {
            SoundType sound = block.getSoundType();
            level.playSound(null, last, sound.getPlaceSound(), SoundSource.PLAYERS, 0.6F,
                    sound.getPitch() * (0.9F + level.random.nextFloat() * 0.2F));
        }
    }
}

package com.zamu.dojutsu.world;

import com.zamu.dojutsu.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Cuando se derrite un {@link JutsuIceBlock} (F11/DJT-414). Guarda la hora del mundo y no lo que falta: asi cuenta tambien el tiempo que la
 * zona pasa descargada, y se derrite nada mas volver. Los avisos de bloque del juego se paran con la zona.
 */
public class JutsuIceBlockEntity extends BlockEntity {

    private static final String MELT_AT = "melt_at";
    private static final long NEVER = Long.MAX_VALUE;

    private long meltAt = NEVER;

    public JutsuIceBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.JUTSU_ICE.get(), pos, state);
    }

    protected JutsuIceBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public void meltAt(long gameTime) {
        this.meltAt = gameTime;
        this.setChanged();
    }

    static void tick(Level level, BlockPos pos, BlockState state, JutsuIceBlockEntity ice) {
        if (level.getGameTime() >= ice.meltAt && state.getBlock() instanceof JutsuIceBlock block) {
            block.melt((ServerLevel) level, pos, state);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLong(MELT_AT, meltAt);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        meltAt = tag.contains(MELT_AT) ? tag.getLong(MELT_AT) : NEVER;
    }
}

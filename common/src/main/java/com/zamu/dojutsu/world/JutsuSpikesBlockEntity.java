package com.zamu.dojutsu.world;

import com.zamu.dojutsu.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Como estan puestos los picos de un {@link JutsuSpikesBlock}: su giro, su escala y cual de los modelos es. Lo recibe tambien el cliente. */
public final class JutsuSpikesBlockEntity extends JutsuIceBlockEntity {

    private float yaw;
    private float scale = 1.0F;
    private int frame;

    public JutsuSpikesBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.JUTSU_SPIKES.get(), pos, state);
    }

    public void look(float yaw, float scale, int frame) {
        this.yaw = yaw;
        this.scale = scale;
        this.frame = frame;
        this.setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public float yaw() {
        return yaw;
    }

    public float scale() {
        return scale;
    }

    public int frame() {
        return frame;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putFloat("yaw", yaw);
        tag.putFloat("scale", scale);
        tag.putInt("frame", frame);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        yaw = tag.getFloat("yaw");
        scale = tag.getFloat("scale");
        frame = tag.getInt("frame");
    }
}

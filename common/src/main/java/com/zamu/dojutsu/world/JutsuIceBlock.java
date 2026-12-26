package com.zamu.dojutsu.world;

import com.mojang.serialization.MapCodec;
import com.zamu.dojutsu.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Hielo de jutsu (F11/DJT-414): una casilla maciza que en vez de un cubo dibuja su trozo de un modelo grande. Se pica trozo a trozo,
 * como el hielo compacto, no suelta nada y se derrite sola (ver {@link JutsuIceBlockEntity}).
 */
public class JutsuIceBlock extends BaseEntityBlock {

    public static final int MAX_PARTS = 256;

    /** Que trozo del modelo es: el orden de las casillas de su forma. */
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, MAX_PARTS - 1);

    private static final MapCodec<JutsuIceBlock> CODEC = simpleCodec(JutsuIceBlock::new);

    public JutsuIceBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(PART, 0));
    }

    @Override
    protected MapCodec<? extends JutsuIceBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /** Transparente: deja pasar la luz entera y no oscurece lo de al lado. */
    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0F;
    }

    protected BlockEntityType<? extends JutsuIceBlockEntity> entityType() {
        return ModBlockEntities.JUTSU_ICE.get();
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new JutsuIceBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, entityType(), JutsuIceBlockEntity::tick);
    }

    /** Se deshace en esquirlas; uno de cada cuatro suena, que son muchos a la vez. */
    void melt(ServerLevel level, BlockPos pos, BlockState state) {
        level.removeBlock(pos, false);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                10, 0.35D, 0.35D, 0.35D, 0.05D);
        meltDust(level, pos);
        if (level.random.nextInt(4) == 0) {
            SoundType sound = state.getSoundType();
            level.playSound(null, pos, sound.getBreakSound(), SoundSource.BLOCKS, 0.4F, 0.9F + level.random.nextFloat() * 0.4F);
        }
    }

    /** Lo que queda en el aire al deshacerse. */
    protected void meltDust(ServerLevel level, BlockPos pos) {
        level.sendParticles(ParticleTypes.SNOWFLAKE, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 2, 0.4D, 0.4D, 0.4D, 0.01D);
    }
}

package com.zamu.dojutsu.entity;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * El golem de Ice Golem (F11/DJT-405). El datapack hace {@code summon snow_golem} sin calabaza: se porta como el del juego (se
 * derrite con el calor y la lluvia, tira nieve a los monstruos y la deja al andar) y no suelta nada. Lo suyo es salir del suelo,
 * romperse al morir y no atacar a quien lo creo, como {@link EarthGolemEntity}.
 */
public class IceGolemEntity extends SnowGolem implements SummonedGolem {

    private static final EntityDataAccessor<Boolean> DATA_RISING =
            SynchedEntityData.defineId(IceGolemEntity.class, EntityDataSerializers.BOOLEAN);

    private final GolemCreator creator = new GolemCreator();
    private final GolemRise rise = new GolemRise(10, 2.0F);

    public IceGolemEntity(EntityType<? extends IceGolemEntity> type, Level level) {
        super(type, level);
        setPumpkin(false);
    }

    @Override
    public void setCreator(LivingEntity creator) {
        this.creator.set(creator);
    }

    /** El del juego solo va a por monstruos; quien lo creo puede ser uno. */
    @Override
    public boolean canAttack(LivingEntity target) {
        return !creator.is(target) && super.canAttack(target);
    }

    @Override
    public void setTarget(LivingEntity target) {
        if (!creator.is(target)) {
            super.setTarget(target);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        creator.save(tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        creator.load(tag);
    }

    @Override
    public void startRising() {
        this.entityData.set(DATA_RISING, true);
    }

    public boolean isRising() {
        return this.entityData.get(DATA_RISING);
    }

    /** Cuanto por debajo de su sitio hay que dibujarlo. */
    public float sunkBlocks(float partialTick) {
        return isRising() ? rise.sunkBlocks(partialTick) : 0.0F;
    }

    @Override
    public void tick() {
        super.tick();
        if (!isRising()) {
            return;
        }
        boolean out = rise.advance();
        if (level() instanceof ServerLevel server) {
            rise.dust(server, this, 0.4D);
            if (out) {
                this.entityData.set(DATA_RISING, false);
            }
        }
    }

    /** Quieto mientras sale: ni anda ni tira. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isRising();
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return isRising() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || super.isInvulnerableTo(source);
    }

    /** Se rompe en el sitio, en vez de caer de lado. */
    @Override
    protected void tickDeath() {
        if (level() instanceof ServerLevel server && !isRemoved()) {
            double middle = getY() + getBbHeight() * 0.5D;
            for (BlockState piece : new BlockState[] {Blocks.PACKED_ICE.defaultBlockState(), Blocks.SNOW_BLOCK.defaultBlockState()}) {
                server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, piece),
                        getX(), middle, getZ(), 40, 0.35D, 0.5D, 0.35D, 0.1D);
            }
            server.playSound(null, getX(), middle, getZ(), SoundEvents.GLASS_BREAK, SoundSource.NEUTRAL, 1.0F, 0.8F);
            remove(RemovalReason.KILLED);
        }
    }

    /** El {@code DeathLootTable:''} del datapack. */
    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_RISING, false);
    }
}

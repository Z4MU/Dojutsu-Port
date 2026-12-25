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

/**
 * El golem de Ice Golem (F11/DJT-405). El datapack hace {@code summon snow_golem} sin calabaza: se porta como el del juego (se
 * derrite con el calor y la lluvia, tira nieve a los monstruos y la deja al andar) y no suelta nada. Lo suyo es salir del suelo,
 * romperse al morir y no atacar a quien lo creo, como {@link EarthGolemEntity}.
 */
public class IceGolemEntity extends SnowGolem implements SummonedGolem {

    private static final EntityDataAccessor<Boolean> DATA_RISING =
            SynchedEntityData.defineId(IceGolemEntity.class, EntityDataSerializers.BOOLEAN);

    /** El mismo aviso con el que el golem de hierro da su golpe; el de nieve no usa ninguno. */
    private static final byte THROW_EVENT = 4;

    private final GolemCreator creator = new GolemCreator();
    private final GolemRise rise = new GolemRise(10, 2.2F);
    private int thrownAt = -1;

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

    /** Se rompe en placas en el sitio, en vez de caer de lado. */
    @Override
    protected void tickDeath() {
        deathTime++;
        setDeltaMovement(0.0D, Math.min(getDeltaMovement().y, 0.0D), 0.0D); // el empujon del ultimo golpe se llevaria las placas
        if (!(level() instanceof ServerLevel server) || isRemoved()) {
            return;
        }
        if (deathTime == 1) {
            double middle = getY() + getBbHeight() * 0.5D;
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()),
                    getX(), middle, getZ(), 24, 0.35D, 0.5D, 0.35D, 0.1D);
            server.playSound(null, getX(), middle, getZ(), SoundEvents.GLASS_BREAK, SoundSource.NEUTRAL, 1.0F, 0.8F);
        } else if (deathTime >= IceGolemMotion.SHATTER_TICKS) {
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        super.performRangedAttack(target, power);
        level().broadcastEntityEvent(this, THROW_EVENT);
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event == THROW_EVENT) {
            thrownAt = tickCount;
        } else {
            super.handleEntityEvent(event);
        }
    }

    /** Cuanto tiene levantado el brazo derecho, de 0 a 1. Solo en el cliente. */
    public float armRaise(float partialTick) {
        return thrownAt < 0 ? 0.0F : IceGolemMotion.raise(tickCount - thrownAt + partialTick);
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

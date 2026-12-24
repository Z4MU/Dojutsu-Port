package com.zamu.dojutsu.entity;

import java.util.UUID;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * El golem de Earth Golem (F11/DJT-333). El datapack hace {@code summon iron_golem}: se comporta igual que uno salvaje, sin
 * caducidad, y no suelta nada. Lo suyo es salir del suelo al invocarlo, desmoronarse al morir y no atacar nunca a quien lo creo,
 * aunque le pegue (DJT-335, a peticion del usuario: el del datapack se volvia contra el).
 */
public class EarthGolemEntity extends IronGolem {

    private static final EntityDataAccessor<Boolean> DATA_RISING =
            SynchedEntityData.defineId(EarthGolemEntity.class, EntityDataSerializers.BOOLEAN);

    private static final String CREATOR_KEY = "Creator";

    private UUID creator; // null: uno puesto con /summon, salvaje
    private int risenTicks; // cada lado cuenta los suyos

    public EarthGolemEntity(EntityType<? extends EarthGolemEntity> type, Level level) {
        super(type, level);
    }

    public void setCreator(LivingEntity creator) {
        this.creator = creator.getUUID();
    }

    private boolean isCreator(LivingEntity other) {
        return creator != null && other != null && creator.equals(other.getUUID());
    }

    /** Todos sus objetivos pasan por aqui: ni devuelve los golpes de quien lo creo ni lo elige por estar enfadado. */
    @Override
    public boolean canAttack(LivingEntity target) {
        return !isCreator(target) && super.canAttack(target);
    }

    @Override
    public void setTarget(LivingEntity target) {
        if (!isCreator(target)) {
            super.setTarget(target);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (creator != null) {
            tag.putUUID(CREATOR_KEY, creator);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        creator = tag.hasUUID(CREATOR_KEY) ? tag.getUUID(CREATOR_KEY) : null;
    }

    /** Empieza a salir del suelo. Es solo el dibujo: la entidad ya esta en su sitio. No se guarda con el mundo. */
    public void startRising() {
        this.entityData.set(DATA_RISING, true);
    }

    public boolean isRising() {
        return this.entityData.get(DATA_RISING);
    }

    /** Cuanto por debajo de su sitio hay que dibujarlo: rapido al principio y frenando al llegar. */
    public float sunkBlocks(float partialTick) {
        return isRising() ? GolemRise.sunkBlocks(risenTicks + partialTick) : 0.0F;
    }

    @Override
    public void tick() {
        super.tick();
        if (!isRising()) {
            return;
        }
        risenTicks++;
        if (level() instanceof ServerLevel server) {
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, groundOr(Blocks.DIRT.defaultBlockState())),
                    getX(), getY() + 0.1D, getZ(), 12, 0.7D, 0.1D, 0.7D, 0.1D);
            if (risenTicks % 4 == 1) {
                server.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.1D, getZ(), 4, 0.8D, 0.05D, 0.8D, 0.02D);
            }
            if (risenTicks >= GolemRise.TICKS) {
                this.entityData.set(DATA_RISING, false);
            }
        }
    }

    private BlockState groundOr(BlockState fallback) {
        BlockState ground = getBlockStateOn();
        return ground.isAir() ? fallback : ground;
    }

    /** Quieto mientras sale: ni anda ni pega. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isRising();
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return isRising() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || super.isInvulnerableTo(source);
    }

    /** Se desmorona en el sitio, en vez de caer de lado. */
    @Override
    protected void tickDeath() {
        if (level() instanceof ServerLevel server && !isRemoved()) {
            double middle = getY() + getBbHeight() * 0.5D;
            for (BlockState rock : new BlockState[] {Blocks.DIRT.defaultBlockState(), Blocks.COBBLESTONE.defaultBlockState()}) {
                server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, rock),
                        getX(), middle, getZ(), 70, 0.6D, 0.8D, 0.6D, 0.12D);
            }
            server.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.4D, getZ(), 20, 0.8D, 0.3D, 0.8D, 0.04D);
            server.playSound(null, getX(), middle, getZ(), SoundEvents.STONE_BREAK, SoundSource.NEUTRAL, 1.2F, 0.6F);
            remove(RemovalReason.KILLED);
        }
    }

    /**
     * Suena a piedra y no a hierro (DJT-336). Todos los sonidos del golem de hierro pasan por aqui: pasos, golpes, danos y
     * muerte. El volumen es el que pide el golem; el tono, mas grave que el de un bloque, porque pesa mucho.
     */
    @Override
    public void playSound(SoundEvent sound, float volume, float pitch) {
        if (sound == SoundEvents.IRON_GOLEM_STEP) {
            super.playSound(SoundEvents.STONE_STEP, volume * 0.6F, pitch * 0.6F);
        } else if (sound == SoundEvents.IRON_GOLEM_ATTACK) {
            super.playSound(SoundEvents.DEEPSLATE_BREAK, volume, pitch * 0.6F);
        } else if (sound == SoundEvents.IRON_GOLEM_HURT || sound == SoundEvents.IRON_GOLEM_DAMAGE
                || sound == SoundEvents.IRON_GOLEM_DEATH) {
            super.playSound(SoundEvents.STONE_BREAK, volume, pitch * 0.7F);
        } else if (sound == SoundEvents.IRON_GOLEM_REPAIR) {
            super.playSound(SoundEvents.STONE_PLACE, volume, pitch * 0.8F);
        } else {
            super.playSound(sound, volume, pitch);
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

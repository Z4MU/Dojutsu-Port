package com.zamu.dojutsu.entity;

import com.zamu.dojutsu.registry.ModEntities;
import java.util.function.BiConsumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Lo que se golpea de la bola de Chibaku Tensei (DJT-508): una caja invisible de su tamano. El dibujo va aparte, y cuanto aguanta lo
 * decide quien la crea. No frena a nadie, no se guarda con el mundo y se va sola si nadie la retira.
 */
public final class RockBallEntity extends Entity {

    public static final float SIZE = 7.0F;

    private BiConsumer<DamageSource, Float> onHurt = (source, amount) -> { };
    private int lifetime = 1;

    public RockBallEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public static RockBallEntity create(ServerLevel level, Vec3 centre, int lifetime, BiConsumer<DamageSource, Float> onHurt) {
        RockBallEntity ball = new RockBallEntity(ModEntities.ROCK_BALL.get(), level);
        ball.setPos(centre.x, centre.y - SIZE / 2.0F, centre.z);
        ball.lifetime = lifetime;
        ball.onHurt = onHurt;
        return ball;
    }

    @Override
    public void tick() {
        super.tick();
        invulnerableTime = Math.max(0, invulnerableTime - 1); // solo lo mira el dano de zona, que se repite cada tick
        if (!level().isClientSide && tickCount >= lifetime) {
            discard();
        }
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved() || amount <= 0.0F) {
            return false;
        }
        onHurt.accept(source, amount);
        return true;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}

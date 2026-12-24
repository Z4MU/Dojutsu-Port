package com.zamu.dojutsu.neoforge.mixin;

import com.zamu.dojutsu.domain.fire.BlackBurn;
import com.zamu.dojutsu.world.BlackBurning;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * El color de las llamas de cada entidad (DJT-376). Va en el bit 2 de las marcas que Minecraft ya sincroniza (arde, corre,
 * brilla...), que esta sin usar: lo ven todos, tambien quien llega despues. Se guarda con el fuego que le quede, asi que
 * sigue igual al cambiar de dimension o volver a entrar. Hay uno igual en cada loader.
 */
@Mixin(Entity.class)
public abstract class EntityFireMixin implements BlackBurning {

    @Unique
    private static final int DOJUTSU$BLACK_FLAG = 2;

    @Unique
    private static final String DOJUTSU$SAVED = "dojutsu_black_fire";

    /** Solo existe si alguna vez la toco el fuego negro. */
    @Unique
    private BlackBurn dojutsu$burn;

    /** Solo en el cliente: en este tick toca fuego negro. Minecraft borra alli lo que arde en cada tick, y esto con ello. */
    @Unique
    private boolean dojutsu$touchingBlack;

    @Shadow
    protected abstract boolean getSharedFlag(int flag);

    @Shadow
    protected abstract void setSharedFlag(int flag, boolean set);

    @Shadow
    public abstract int getRemainingFireTicks();

    @Shadow
    public abstract Level level();

    @Override
    public boolean dojutsu$isBlackFire() {
        boolean fromServer = getSharedFlag(DOJUTSU$BLACK_FLAG);
        return level().isClientSide ? BlackBurn.seen(getRemainingFireTicks() > 0, dojutsu$touchingBlack, fromServer) : fromServer;
    }

    @Override
    public void dojutsu$touchBlackFire() {
        if (level().isClientSide) {
            dojutsu$touchingBlack = true;
            return;
        }
        if (dojutsu$burn == null) {
            dojutsu$burn = new BlackBurn();
        }
        dojutsu$burn.touch();
        dojutsu$show();
    }

    @Inject(method = "baseTick", at = @At("HEAD"))
    private void dojutsu$beforeTick(CallbackInfo ci) {
        dojutsu$touchingBlack = false;
        if (dojutsu$burn != null && !level().isClientSide) {
            dojutsu$burn.before(getRemainingFireTicks());
        }
    }

    @Inject(method = "baseTick", at = @At("TAIL"))
    private void dojutsu$afterTick(CallbackInfo ci) {
        if (dojutsu$burn != null && !level().isClientSide) {
            dojutsu$burn.after(getRemainingFireTicks());
            dojutsu$show();
        }
    }

    @Inject(method = "saveWithoutId", at = @At("RETURN"))
    private void dojutsu$save(CompoundTag tag, CallbackInfoReturnable<CompoundTag> cir) {
        if (dojutsu$burn != null && dojutsu$burn.isBlack() && getRemainingFireTicks() > 0) {
            tag.putBoolean(DOJUTSU$SAVED, true);
        }
    }

    @Inject(method = "load", at = @At("TAIL"))
    private void dojutsu$load(CompoundTag tag, CallbackInfo ci) {
        if (tag.getBoolean(DOJUTSU$SAVED)) {
            dojutsu$burn = new BlackBurn();
            dojutsu$burn.restore(getRemainingFireTicks());
            dojutsu$show();
        } else if (dojutsu$burn != null) {
            dojutsu$burn = null;
            setSharedFlag(DOJUTSU$BLACK_FLAG, false);
        }
    }

    @Unique
    private void dojutsu$show() {
        if (dojutsu$isBlackFire() != dojutsu$burn.isBlack()) {
            setSharedFlag(DOJUTSU$BLACK_FLAG, dojutsu$burn.isBlack());
        }
    }
}

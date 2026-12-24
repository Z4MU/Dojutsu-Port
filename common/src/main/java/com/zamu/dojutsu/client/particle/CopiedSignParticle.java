package com.zamu.dojutsu.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;

/**
 * Letra del Sharingan al copiar un jutsu (DJT-360). <b>Solo cliente.</b> Usa las letras de la mesa de encantamientos de
 * Minecraft, en rojo. La "velocidad" que recibe es el camino entero: lo recorre en {@link #TRAVEL_TICKS}, acelerando.
 */
public final class CopiedSignParticle extends TextureSheetParticle {

    private static final int TRAVEL_TICKS = 8;

    private final double startX;
    private final double startY;
    private final double startZ;
    private final double pathX;
    private final double pathY;
    private final double pathZ;

    private CopiedSignParticle(ClientLevel level, double x, double y, double z, double pathX, double pathY,
            double pathZ) {
        super(level, x, y, z);
        this.startX = x;
        this.startY = y;
        this.startZ = z;
        this.pathX = pathX;
        this.pathY = pathY;
        this.pathZ = pathZ;
        this.lifetime = TRAVEL_TICKS;
        this.quadSize = 0.09F + this.random.nextFloat() * 0.05F;
        this.hasPhysics = false;
        this.setColor(0.85F + this.random.nextFloat() * 0.15F, 0.08F, 0.08F);
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }
        double done = (double) this.age / this.lifetime;
        done *= done;
        this.setPos(this.startX + this.pathX * done, this.startY + this.pathY * done, this.startZ + this.pathZ * done);
    }

    @Override
    protected int getLightColor(float partialTick) {
        return LightTexture.FULL_BRIGHT;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
    }

    /** Fabrica que registra cada loader. */
    public static net.minecraft.client.particle.ParticleProvider<SimpleParticleType> provider(SpriteSet sprites) {
        return (type, level, x, y, z, pathX, pathY, pathZ) -> {
            CopiedSignParticle sign = new CopiedSignParticle(level, x, y, z, pathX, pathY, pathZ);
            sign.pickSprite(sprites);
            return sign;
        };
    }
}

package com.zamu.dojutsu.data.state;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Objects;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * El sitio marcado con Kamui (DJT-377): donde y mirando hacia donde. Es el armor stand {@code d.kamui_tp} del datapack,
 * que tambien sobrevivia a salir y a morir; aqui son datos, sin mantener ningun chunk cargado.
 *
 * <p>La dimension se guarda por nombre: si ya no existe (se quito un mod), la marca sigue ahi y simplemente no se puede usar.
 */
public record KamuiMark(ResourceKey<Level> dimension, Vec3 pos, float yaw, float pitch) {

    public static final Codec<KamuiMark> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(KamuiMark::dimension),
            Vec3.CODEC.fieldOf("pos").forGetter(KamuiMark::pos),
            Codec.FLOAT.optionalFieldOf("yaw", 0.0F).forGetter(KamuiMark::yaw),
            Codec.FLOAT.optionalFieldOf("pitch", 0.0F).forGetter(KamuiMark::pitch)
    ).apply(instance, KamuiMark::new));

    public KamuiMark {
        Objects.requireNonNull(dimension, "dimension");
        Objects.requireNonNull(pos, "pos");
    }
}

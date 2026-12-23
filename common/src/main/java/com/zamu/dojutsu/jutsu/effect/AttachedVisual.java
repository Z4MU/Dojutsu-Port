package com.zamu.dojutsu.jutsu.effect;

import com.zamu.dojutsu.entity.ProjectileAnimationSpec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/**
 * Un visual pegado a un jugador que se mueve con el (F11/DJT-249): el Chidori en la mano, la armadura de llamas de
 * Fireproof. Lleva un modelo, unas particulas o las dos cosas; mientras un jutsu no tenga arte, se ven las de su
 * afinidad.
 *
 * @param attach        a que parte del cuerpo
 * @param model         item cuyo modelo se dibuja, o vacio si solo hay particulas
 * @param particle      id de la particula, o {@code ""} si no hay
 * @param scale         tamano del modelo
 * @param animation     giro, latido y fotogramas, los mismos que un proyectil (DJT-243)
 * @param durationTicks cuanto dura si nadie lo quita antes
 */
public record AttachedVisual(VfxAttach attach, ItemStack model, String particle, float scale,
        ProjectileAnimationSpec animation, int durationTicks) {

    private static final StreamCodec<RegistryFriendlyByteBuf, ProjectileAnimationSpec> ANIMATION =
            StreamCodec.composite(
                    ByteBufCodecs.FLOAT, ProjectileAnimationSpec::spinDegreesPerTick,
                    ByteBufCodecs.FLOAT, ProjectileAnimationSpec::pulseAmplitude,
                    ByteBufCodecs.FLOAT, ProjectileAnimationSpec::pulseRate,
                    ByteBufCodecs.FLOAT, ProjectileAnimationSpec::overshoot,
                    ByteBufCodecs.VAR_INT, ProjectileAnimationSpec::frames,
                    ByteBufCodecs.VAR_INT, ProjectileAnimationSpec::frameTicks,
                    ProjectileAnimationSpec::new);

    public static final StreamCodec<RegistryFriendlyByteBuf, AttachedVisual> CODEC = StreamCodec.composite(
            ByteBufCodecs.BYTE.map(VfxAttach::fromId, attach -> (byte) attach.ordinal()), AttachedVisual::attach,
            ItemStack.OPTIONAL_STREAM_CODEC, AttachedVisual::model,
            ByteBufCodecs.STRING_UTF8, AttachedVisual::particle,
            ByteBufCodecs.FLOAT, AttachedVisual::scale,
            ANIMATION, AttachedVisual::animation,
            ByteBufCodecs.VAR_INT, AttachedVisual::durationTicks,
            AttachedVisual::new);

    AttachedVisual withDuration(int ticks) {
        return new AttachedVisual(attach, model, particle, scale, animation, ticks);
    }
}

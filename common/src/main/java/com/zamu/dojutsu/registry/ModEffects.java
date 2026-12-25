package com.zamu.dojutsu.registry;

import com.zamu.dojutsu.DojutsuMod;
import com.zamu.dojutsu.dojutsu.ability.GenjutsuEffect;
import com.zamu.dojutsu.dojutsu.ability.EntombedEffect;
import com.zamu.dojutsu.dojutsu.ability.TsukuyomiEffect;
import com.zamu.dojutsu.jutsu.effect.GroundedEffect;
import com.zamu.dojutsu.platform.PlatformServices;
import com.zamu.dojutsu.platform.Registrar;
import com.zamu.dojutsu.platform.RegistryEntry;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;

/** Registro de estados del mod (los "efectos" de Minecraft). */
public final class ModEffects {

    private static final Registrar<MobEffect> EFFECTS = PlatformServices.REGISTRAR.create(Registries.MOB_EFFECT);

    private static final RegistryEntry<MobEffect> TSUKUYOMI =
            EFFECTS.register(DojutsuMod.id("tsukuyomi"), TsukuyomiEffect::new);

    private static final RegistryEntry<MobEffect> GENJUTSU =
            EFFECTS.register(DojutsuMod.id("genjutsu"), GenjutsuEffect::new);

    private static final RegistryEntry<MobEffect> GROUNDED =
            EFFECTS.register(DojutsuMod.id("grounded"), GroundedEffect::new);

    private static final RegistryEntry<MobEffect> ENTOMBED =
            EFFECTS.register(DojutsuMod.id("entombed"), EntombedEffect::new);

    private ModEffects() {
    }

    /** Estar atrapado en Tsukuyomi (DJT-389). */
    public static Holder<MobEffect> tsukuyomi() {
        return BuiltInRegistries.MOB_EFFECT.wrapAsHolder(TSUKUYOMI.get());
    }

    /** Estar en el Genjutsu del Sharingan (DJT-394). */
    public static Holder<MobEffect> genjutsu() {
        return BuiltInRegistries.MOB_EFFECT.wrapAsHolder(GENJUTSU.get());
    }

    /** No poder saltar (DJT-500). */
    public static Holder<MobEffect> grounded() {
        return BuiltInRegistries.MOB_EFFECT.wrapAsHolder(GROUNDED.get());
    }

    /** Estar dentro de la bola de Chibaku Tensei (DJT-508). */
    public static Holder<MobEffect> entombed() {
        return BuiltInRegistries.MOB_EFFECT.wrapAsHolder(ENTOMBED.get());
    }

    /** Confirma el registro. Llamar durante la inicializacion del mod. */
    public static void register() {
        EFFECTS.commit();
    }
}

package com.zamu.dojutsu.jutsu.effect;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.zamu.dojutsu.core.NinjaSfx;
import com.zamu.dojutsu.data.NinjaData;
import com.zamu.dojutsu.jutsu.JutsuEntry;
import com.zamu.dojutsu.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;

/**
 * Familia CURACION (F4/DJT-076). A quien cura lo dice cada jutsu con {@code "who"} (DJT-417), como su {@code cast.mcfunction}:
 * <ul>
 *   <li>{@code nearest} (def.): al ser vivo mas cercano, nunca a quien lanza.
 *   <li>{@code aimed}: a quien se mira (healing, mystical_palm). Desvio aprobado por el usuario (DJT-420).
 *   <li>{@code group}: a todos los que haya, menos a quien lanza y a los monstruos hostiles (wide_healing). Lo segundo, desvio aprobado (DJT-422).
 *   <li>{@code self}: solo a quien lanza, y no hace falta nadie cerca (regenerative_healing, creation_rebirth).
 * </ul>
 * Sin nadie a quien curar no se lanza ni cobra ({@code canApply}).
 *
 * <p>Parametros: {@code radius} (def. 3) · {@code clears} (ids de efectos que quita antes de curar) · {@code effects} (lista de
 * {@link MobEffectSpec}) · {@code soundRange} (a cuantos bloques se oye; def. 5) · {@code pulse} ({@link Pulse}) · {@code layers}
 * ({@link HealVisuals}).
 *
 * <p>La puerta de <b>habilidad</b> {@code medical} (DJT-083) es la del datapack entre cuatro.
 */
public final class HealEffect implements JutsuEffect {

    private static final int SOUND_TICKS = 20;

    /** A quien cura. */
    enum Who {
        NEAREST, AIMED, GROUP, SELF
    }

    /** {@code "pulse"}: cura seguida ({@link HealChannel}), tanta vida cada tantos ticks. */
    record Pulse(int ticks, float health) {

        static Optional<Pulse> parse(JsonObject json) {
            if (!json.has("pulse")) {
                return Optional.empty();
            }
            JsonObject pulse = GsonHelper.getAsJsonObject(json, "pulse");
            return Optional.of(new Pulse(Math.max(1, GsonHelper.getAsInt(pulse, "ticks")), GsonHelper.getAsFloat(pulse, "health")));
        }
    }

    /** Parametros de la familia (puro y testeable). */
    public record Params(Who who, double radius, List<String> clears, List<MobEffectSpec> effects, double soundRange, Optional<Pulse> pulse,
            List<HealVisuals.Layer> layers) {

        public static Params parse(JsonObject json) {
            List<String> clears = new ArrayList<>();
            GsonHelper.getAsJsonArray(json, "clears", new JsonArray()).forEach(id -> clears.add(id.getAsString()));
            return new Params(Who.valueOf(GsonHelper.getAsString(json, "who", "nearest").toUpperCase(Locale.ROOT)),
                    GsonHelper.getAsDouble(json, "radius", 3.0D), List.copyOf(clears),
                    MobEffectSpec.parseList(json, "effects"), GsonHelper.getAsDouble(json, "soundRange", 5.0D), Pulse.parse(json), HealVisuals.parse(json));
        }
    }

    /** Le falta el chakra maximo que pide ({@code "minMaxChakra"}, el {@code d.mchakra} del datapack; DJT-423). Solo a jugadores. */
    public static boolean lacksMaxChakra(LivingEntity caster, JutsuEntry jutsu) {
        return caster instanceof ServerPlayer player && NinjaData.get(player).chakra().maxChakra() < minMaxChakra(jutsu);
    }

    public static int minMaxChakra(JutsuEntry jutsu) {
        return GsonHelper.getAsInt(jutsu.effectParams().getAsJsonObject(), "minMaxChakra", 0);
    }

    @Override
    public boolean canApply(ServerLevel level, LivingEntity caster, JutsuEntry jutsu) {
        return !lacksMaxChakra(caster, jutsu) && !healed(level, caster, Params.parse(jutsu.effectParams().getAsJsonObject())).isEmpty();
    }

    @Override
    public void apply(ServerLevel level, LivingEntity caster, JutsuEntry jutsu) {
        Params params = Params.parse(jutsu.effectParams().getAsJsonObject());
        List<LivingEntity> healed = healed(level, caster, params);
        if (params.pulse().isPresent() && !healed.isEmpty()) {
            pulse(level, caster, healed.get(0), params, params.pulse().get(), 0);
            HealVisuals.play(level, caster, healed, jutsu, params.layers());
            if (caster instanceof ServerPlayer player) {
                HealChannel.start(player, jutsu, params.pulse().get());
            }
            return;
        }
        for (LivingEntity target : healed) {
            params.clears().forEach(id -> clear(target, id));
            params.effects().forEach(spec -> spec.applyTo(target));
            if (params.layers().isEmpty()) {
                VfxService.playAt(level, jutsu, target, 1.0D); // sobre cada curado, no sobre quien lanza (F11/DJT-239)
            }
        }
        if (!healed.isEmpty()) {
            HealVisuals.play(level, caster, healed, jutsu, params.layers());
            playHealSound(level, caster, params.soundRange());
        }
    }

    /** Un pulso de la cura seguida. Suena una vez por segundo, como el {@code sfx} del datapack. */
    static void pulse(ServerLevel level, LivingEntity caster, LivingEntity target, Params params, Pulse pulse, int age) {
        if (!target.getType().is(EntityTypeTags.IGNORES_POISON_AND_REGEN)) { // a los no muertos tampoco los regenera el juego
            target.heal(pulse.health());
        }
        HealVisuals.touch(level, caster, target, params.layers());
        if (age % SOUND_TICKS == 0) {
            playHealSound(level, caster, params.soundRange());
        }
    }

    @Override
    public boolean isRunning(ServerPlayer caster, JutsuEntry jutsu) {
        return HealChannel.isRunning(caster, jutsu);
    }

    private static List<LivingEntity> healed(ServerLevel level, LivingEntity caster, Params params) {
        return switch (params.who()) {
            case SELF -> List.of(caster);
            case NEAREST -> NearestTarget.of(level, caster, params.radius()).stream().toList();
            case AIMED -> AimedTarget.of(level, caster, params.radius()).stream().toList();
            case GROUP -> NearestTarget.allIn(level, caster, params.radius()).stream()
                    .filter(target -> !(target instanceof Enemy)).toList();
        };
    }

    private static void clear(LivingEntity target, String id) {
        BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.parse(id)).ifPresent(target::removeEffect);
    }

    /**
     * El {@code playsound medical_ninjutsu.healing} (F10/DJT-224). El datapack lo repite en los <b>seis</b>
     * {@code cast.mcfunction} medicos; aqui va una vez, en la familia que todos comparten.
     *
     * <p><b>Ahora si se copia el volumen literal</b> (F10/DJT-227). DJT-224 lo bajo a {@code 1.0} razonando
     * que un volumen mayor que 1 no suena mas fuerte sino que amplia el alcance, y que copiar el {@code 10}
     * habria hecho que se oyera a 160 bloques. Lo primero es cierto a medias y lo segundo ya no aplica:
     *
     * <ul>
     *   <li>El cliente <b>recorta la sonoridad a 1.0</b>, pero usa el volumen crudo para la
     *       <b>atenuacion por distancia</b>. Con {@code 10} la curacion suena plana en todo el radio; con
     *       {@code 1.0} se desvanece a los pocos bloques. No era el mismo sonido.</li>
     *   <li>El alcance ya no lo decide el volumen: {@link NinjaSfx} respeta el selector, asi que el 10 no
     *       puede escaparse a 160 bloques.</li>
     * </ul>
     *
     * <p>El radio es el de cada {@code cast.mcfunction}: 5 bloques, y 8 en los que curan a un grupo.
     */
    private static void playHealSound(ServerLevel level, LivingEntity caster, double range) {
        NinjaSfx.at(level, caster.getX(), caster.getY(), caster.getZ(),
                ModSounds.MEDICAL_HEALING.get(), SoundSource.PLAYERS, 10.0F, 1.0F, range);
    }
}

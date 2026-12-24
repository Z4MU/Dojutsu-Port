package com.zamu.dojutsu.jutsu.effect;

import com.google.gson.JsonObject;
import com.zamu.dojutsu.entity.JutsuVisual;
import com.zamu.dojutsu.entity.ProjectileAnimationSpec;
import com.zamu.dojutsu.entity.WaveGrowth;
import com.zamu.dojutsu.jutsu.JutsuEntry;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Pinta el visual de un jutsu en el servidor: unas particulas siempre y, si la tecnica lo declara, un modelo
 * (F11/DJT-239). Todos los clientes cercanos lo ven.
 *
 * <p>Los campos estan en {@link EffectVfx}. El modelo lo lleva una entidad propia, {@link JutsuVisual}, que se retira
 * sola (DJT-303).
 */
public final class VfxService {

    private VfxService() {
    }

    /**
     * Dibuja el visual de un jutsu en un punto.
     *
     * @param radius radio del efecto, para dispersar las particulas a su tamano cuando la tecnica no declara
     *               uno propio: un jutsu de area de 10 bloques no puede verse igual que uno de 2
     */
    public static void play(ServerLevel level, JutsuEntry jutsu, Vec3 at, double radius) {
        burst(level, jutsu, at, radius);
        place(level, jutsu, at, 0.0F, null);
    }

    /**
     * El visual de algo que se queda en un sitio un tiempo dado, como una jaula (F11/DJT-306): el modelo dura lo mismo.
     *
     * @param at            el suelo; {@code vfxModelOffsetY} sube desde ahi el centro del modelo
     * @param durationTicks cuanto dura, o 0 para lo que declare la tecnica
     */
    static void playFor(ServerLevel level, JutsuEntry jutsu, Vec3 at, double radius, int durationTicks) {
        burst(level, jutsu, at, radius);
        place(level, jutsu, at, 0.0F, null, durationTicks, 1.0F);
    }

    /** Atajo para el caso comun: el visual sale del propio caster y mira hacia donde el. */
    public static void playAt(ServerLevel level, JutsuEntry jutsu, Entity caster, double radius) {
        burst(level, jutsu, caster.position(), radius);
        place(level, jutsu, caster.position(), caster.getYRot(), null);
    }

    /**
     * El visual sobre una victima (F11/DJT-311): a sus pies, mirando hacia donde mira quien lanza y a la medida de su
     * cuerpo. Ella no lo ve en primera persona, que le taparia la pantalla.
     */
    static void playOn(ServerLevel level, JutsuEntry jutsu, LivingEntity caster, LivingEntity target) {
        burst(level, jutsu, target.position(), target.getBbWidth());
        // "vfxRandomYaw" (DJT-340): cada uno girado a su manera, para que no se fundan los de victimas juntas.
        float yaw = GsonHelper.getAsBoolean(jutsu.effectParams().getAsJsonObject(), "vfxRandomYaw", false)
                ? level.random.nextFloat() * 360.0F : caster.getYRot();
        place(level, jutsu, target.position(), yaw, target, 0,
                fitScale(target.getBbWidth(), target.getBbHeight()));
    }

    /** Un solo visual para todo el lanzamiento, a su tamano y sin esconderselo a la victima (F11/DJT-339). */
    static void playOnce(ServerLevel level, JutsuEntry jutsu, LivingEntity caster, LivingEntity target) {
        burst(level, jutsu, target.position(), target.getBbWidth());
        place(level, jutsu, target.position(), caster.getYRot(), null);
    }

    /** El visual encima de quien lanza, que no lo ve en primera persona (F11/DJT-319). */
    static void playOver(ServerLevel level, JutsuEntry jutsu, LivingEntity caster) {
        burst(level, jutsu, caster.position(), 1.0D);
        placeOver(level, jutsu, caster);
    }

    /** Lo mismo, solo el modelo: para repetirlo. */
    static void placeOver(ServerLevel level, JutsuEntry jutsu, LivingEntity caster) {
        // La altura esta pensada para alguien de pie: nadando o agachado, la cara queda mas abajo (DJT-330)
        double lower = caster.getEyeHeight(Pose.STANDING) - caster.getEyeHeight();
        place(level, jutsu, caster.position().subtract(0.0D, lower, 0.0D), caster.getYHeadRot(), caster);
    }

    /** Por cuanto agrandar un modelo hecho para un jugador; nunca lo encoge, y al dragon del End no lo cubre. */
    static float fitScale(float width, float height) {
        return Math.clamp(Math.max(width / 0.9F, height / 1.9F), 1.0F, 3.0F);
    }

    /**
     * El visual de un jutsu que se queda pegado a quien lo lanza (F11/DJT-249): el estallido de siempre al lanzar y
     * despues el modelo o las particulas siguiendolo. Volver a lanzarlo lo renueva.
     *
     * @param key           identifica el visual entre los del jugador: repetirla lo renueva
     * @param fallback      donde va si el jutsu no lo declara
     * @param durationTicks cuanto dura si nadie lo quita antes
     */
    public static void playAttached(ServerLevel level, JutsuEntry jutsu, LivingEntity caster, String key,
            VfxAttach fallback, int durationTicks) {
        Optional<AttachedVisual> attached = caster instanceof ServerPlayer
                ? EffectVfx.attached(jutsu, fallback, durationTicks) : Optional.empty();
        if (attached.isEmpty()) {
            playAt(level, jutsu, caster, 1.0D);
            return;
        }
        burst(level, jutsu, caster.position(), 1.0D); // sin modelo en el sitio: ya lo lleva puesto el jugador
        AttachedVisualService.start((ServerPlayer) caster, key, attached.get());
    }

    /**
     * Pone solo el modelo, si la tecnica lo declara.
     *
     * @param yaw        hacia donde mira
     * @param hiddenFrom quien no debe verlo en primera persona porque aparece encima de el, o {@code null}
     */
    static void place(ServerLevel level, JutsuEntry jutsu, Vec3 at, float yaw, Entity hiddenFrom) {
        place(level, jutsu, at, yaw, hiddenFrom, 0, 1.0F);
    }

    /**
     * El modelo de quien acaba de llegar de un teletransporte (F11/DJT-314). {@code arrivalFrames}: cuantos fotogramas propios
     * tiene la llegada, numerados justo detras de los de la salida y con su mismo ritmo. Sin ellos, el mismo en los dos sitios.
     */
    static void placeArrival(ServerLevel level, JutsuEntry jutsu, Vec3 at, float yaw, Entity arriving) {
        JsonObject json = jutsu.effectParams().getAsJsonObject();
        ProjectileAnimationSpec leaving = ProjectileAnimationSpec.parse(json);
        int frames = Math.min(GsonHelper.getAsInt(json, "arrivalFrames", 0),
                ProjectileAnimationSpec.MAX_FRAMES - leaving.frames());
        ItemStack model = EffectVfx.modelFor(jutsu);
        if (frames <= 0 || model.isEmpty()) {
            place(level, jutsu, at, yaw, arriving);
            return;
        }
        EffectVfx vfx = EffectVfx.parse(json);
        ProjectileAnimationSpec animation = new ProjectileAnimationSpec(leaving.spinDegreesPerTick(),
                leaving.pulseAmplitude(), leaving.pulseRate(), leaving.overshoot(), frames, leaving.frameTicks());
        JutsuVisual visual = JutsuVisual.create(level, model, vfx.modelScale(), animation, frames * leaving.frameTicks(),
                GsonHelper.getAsBoolean(json, "vfxGrow", true), 0, leaving.frames(),
                at.add(0.0D, vfx.modelOffsetY(), 0.0D), yaw, arriving);
        if (GsonHelper.getAsBoolean(json, "vfxWorldLight", false)) {
            visual.useWorldLight();
        }
        visual.show();
    }

    /**
     * Un segundo modelo a los pies de cada victima, ademas del de quien lanza (F11/DJT-342): {@code "vfxTarget": {"frames",
     * "frameTicks", "scale"}}. Sus fotogramas van numerados justo detras de los del primero, como los de la llegada.
     */
    static void placeOnTarget(ServerLevel level, JutsuEntry jutsu, LivingEntity target) {
        JsonObject json = jutsu.effectParams().getAsJsonObject();
        ItemStack model = EffectVfx.modelFor(jutsu);
        if (!json.has("vfxTarget") || model.isEmpty()) {
            return;
        }
        JsonObject own = GsonHelper.getAsJsonObject(json, "vfxTarget");
        int first = ProjectileAnimationSpec.parse(json).frames();
        int frames = Math.min(GsonHelper.getAsInt(own, "frames", 1), ProjectileAnimationSpec.MAX_FRAMES - first);
        if (frames <= 0) {
            return;
        }
        int frameTicks = GsonHelper.getAsInt(own, "frameTicks", 2);
        JutsuVisual.create(level, model, GsonHelper.getAsFloat(own, "scale", 1.0F)
                        * fitScale(target.getBbWidth(), target.getBbHeight()),
                new ProjectileAnimationSpec(0.0F, 0.0F, 0.0F, 0.0F, frames, frameTicks), frames * frameTicks,
                false, 0, first, target.position(), level.random.nextFloat() * 360.0F, null).show();
    }

    private static void place(ServerLevel level, JutsuEntry jutsu, Vec3 at, float yaw, Entity hiddenFrom,
            int durationTicks, float scale) {
        ItemStack model = EffectVfx.modelFor(jutsu);
        if (model.isEmpty()) {
            return;
        }
        EffectVfx vfx = EffectVfx.parse(jutsu.effectParams().getAsJsonObject());
        JsonObject json = jutsu.effectParams().getAsJsonObject();
        JutsuVisual visual = JutsuVisual.create(level, model, vfx.modelScale() * scale, ProjectileAnimationSpec.parse(json),
                durationTicks > 0 ? durationTicks : vfx.lifetimeTicks(),
                GsonHelper.getAsBoolean(json, "vfxGrow", true), GsonHelper.getAsInt(json, "vfxIntroFrames", 0), 0,
                at.add(0.0D, vfx.modelOffsetY(), 0.0D), yaw, hiddenFrom);
        int outro = GsonHelper.getAsInt(json, "vfxOutroFrames", 0);
        if (outro > 0) {
            visual.endWith(outro);
        }
        if (GsonHelper.getAsBoolean(json, "vfxFaceViewer", false)) {
            visual.faceViewer();
        }
        WaveGrowth.parse(json).ifPresent(visual::growAs);
        if (json.has("vfxDescend")) {
            JsonObject descend = GsonHelper.getAsJsonObject(json, "vfxDescend");
            visual.descendFrom(GsonHelper.getAsFloat(descend, "height"), GsonHelper.getAsInt(descend, "waitTicks", 0),
                    GsonHelper.getAsInt(descend, "ticks", 10));
        }
        if (GsonHelper.getAsBoolean(json, "vfxWorldLight", false)) {
            visual.useWorldLight();
        }
        visual.show();
    }

    private static void burst(ServerLevel level, JutsuEntry jutsu, Vec3 at, double radius) {
        EffectVfx vfx = EffectVfx.parse(jutsu.effectParams().getAsJsonObject());
        double spread = vfx.spreadOr(radius);
        level.sendParticles(vfx.particleFor(jutsu.definition()), at.x, at.y + 0.5D, at.z,
                vfx.count(), spread / 2.0D, 0.5D, spread / 2.0D, vfx.speed());
    }
}

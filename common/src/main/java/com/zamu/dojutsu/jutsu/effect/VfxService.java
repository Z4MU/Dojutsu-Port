package com.zamu.dojutsu.jutsu.effect;

import com.zamu.dojutsu.entity.JutsuVisual;
import com.zamu.dojutsu.entity.ProjectileAnimationSpec;
import com.zamu.dojutsu.jutsu.JutsuEntry;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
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
        place(level, jutsu, at, 0.0F, null, durationTicks);
    }

    /** Atajo para el caso comun: el visual sale del propio caster y mira hacia donde el. */
    public static void playAt(ServerLevel level, JutsuEntry jutsu, Entity caster, double radius) {
        burst(level, jutsu, caster.position(), radius);
        place(level, jutsu, caster.position(), caster.getYRot(), null);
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
        place(level, jutsu, at, yaw, hiddenFrom, 0);
    }

    private static void place(ServerLevel level, JutsuEntry jutsu, Vec3 at, float yaw, Entity hiddenFrom,
            int durationTicks) {
        ItemStack model = EffectVfx.modelFor(jutsu);
        if (model.isEmpty()) {
            return;
        }
        EffectVfx vfx = EffectVfx.parse(jutsu.effectParams().getAsJsonObject());
        JutsuVisual.spawn(level, model, vfx.modelScale(),
                ProjectileAnimationSpec.parse(jutsu.effectParams().getAsJsonObject()),
                durationTicks > 0 ? durationTicks : vfx.lifetimeTicks(),
                at.add(0.0D, vfx.modelOffsetY(), 0.0D), yaw, hiddenFrom);
    }

    private static void burst(ServerLevel level, JutsuEntry jutsu, Vec3 at, double radius) {
        EffectVfx vfx = EffectVfx.parse(jutsu.effectParams().getAsJsonObject());
        double spread = vfx.spreadOr(radius);
        level.sendParticles(vfx.particleFor(jutsu.definition()), at.x, at.y + 0.5D, at.z,
                vfx.count(), spread / 2.0D, 0.5D, spread / 2.0D, vfx.speed());
    }
}

package com.zamu.dojutsu.dojutsu.vision;

import com.zamu.dojutsu.core.PlayerTickSystem;
import com.zamu.dojutsu.core.TickPhase;
import com.zamu.dojutsu.data.NinjaData;
import com.zamu.dojutsu.data.state.EyeState;
import com.zamu.dojutsu.dojutsu.EyeAppearance;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/**
 * Ver de noche con el ojo encendido (DJT-517 y DJT-520), como en {@code dojutsu/basic_nv} y el {@code main} de cada ojo: el
 * Sharingan desde dos tomoe, los Mangekyo, el Rinnegan, el Rinne-Sharingan, el Byakugan, el Ketsuryugan y el Tenseigan. Se va al apagar el ojo, y con la fatiga al 98, salvo en el Rinne-Sharingan.
 *
 * <p>Es el efecto de Minecraft, sin icono ni particulas. Si ya se tiene de una pocion, no se toca.
 */
public final class NightVisionService implements PlayerTickSystem {

    private static final int EVERY_TICKS = 10;
    /** Por debajo de 200 ticks Minecraft hace parpadear la vista: se renueva antes. */
    static final int TICKS = 220;
    static final int TOO_STRAINED = 98;

    private static final Set<String> ALWAYS = Set.of("rinnegan", "byakugan", "ketsuryugan", "tenseigan");

    /** A quien se la ha dado un ojo. */
    private static final Set<ServerPlayer> GIVEN = Collections.newSetFromMap(new WeakHashMap<>());

    @Override
    public TickPhase phase() {
        return TickPhase.DOJUTSU;
    }

    @Override
    public void tick(ServerPlayer player) {
        if ((player.server.getTickCount() + player.getId()) % EVERY_TICKS != 0) {
            return;
        }
        MobEffectInstance now = player.getEffect(MobEffects.NIGHT_VISION);
        boolean ours = now != null && !now.isVisible() && !now.isInfiniteDuration() && now.getDuration() <= TICKS;
        if (sees(NinjaData.get(player).eye())) {
            if (now == null || ours) {
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, TICKS, 0, false, false));
                GIVEN.add(player);
            }
        } else if (GIVEN.remove(player) && ours) {
            player.removeEffect(MobEffects.NIGHT_VISION);
        }
    }

    /** Si con ese ojo, encendido y con esa fatiga, se ve de noche. */
    static boolean sees(EyeState eye) {
        String id = eye.poweredEye().orElse("");
        if (id.equals("rinne_sharingan")) {
            return true;
        }
        boolean has = id.equals("sharingan") ? EyeAppearance.hasTwoTomoe(eye) : id.startsWith("mangekyo_") || ALWAYS.contains(id);
        return has && eye.eyeStrain() < TOO_STRAINED;
    }
}

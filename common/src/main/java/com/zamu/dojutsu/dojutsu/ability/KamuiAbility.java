package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.chakra.ChakraService;
import com.zamu.dojutsu.core.NinjaSfx;
import com.zamu.dojutsu.data.NinjaData;
import com.zamu.dojutsu.data.state.KamuiMark;
import java.util.Optional;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * Kamui (Mangekyō de Obito): vuelves al sitio marcado con {@link KamuiMarkAbility}, aunque este en otra dimension.
 * {@code [S05]}, {@code sharingan/mangekyo/obito/kamui_tp}.
 *
 * <p>Coste <b>20 chakra / +2 eye_strain</b> (exento con ojo eterno) y espera de <b>300 ticks</b> ({@code mangekyo_time 300})
 * comun con {@link KamuiOthersAbility}. <b>La marca no se gasta</b> (DJT-377): el datapack tampoco la borra al viajar.
 */
public final class KamuiAbility implements EyeAbility {

    static final int CHAKRA = 20;
    static final int COOLDOWN_TICKS = 300;
    /** Espera comun de los dos Kamui. */
    static final String COOLDOWN_GROUP = "#kamui";
    static final String OPENING = "ability.dojutsu.kamui.opening";

    @Override
    public int chakraCost() {
        return CHAKRA;
    }

    @Override
    public int strainCost() {
        return 2;
    }

    @Override
    public int sharedCooldownTicks(String eyeId) {
        return COOLDOWN_TICKS;
    }

    @Override
    public String sharedCooldownGroup() {
        return COOLDOWN_GROUP;
    }

    @Override
    public boolean canApply(EyeAbilityContext context) {
        return cannotApplyKey(context) == null;
    }

    @Override
    public String cannotApplyKey(EyeAbilityContext context) {
        ServerPlayer caster = context.caster();
        String problem = problem(caster);
        if (problem != null) {
            return problem;
        }
        KamuiMark mark = mark(caster).orElseThrow();
        if (!KamuiArrival.ready(caster, mark, "kamui")) {
            return OPENING;
        }
        return KamuiArrival.landing(caster, mark).isEmpty() ? "ability.dojutsu.kamui.blocked" : null;
    }

    @Override
    public void execute(EyeAbilityContext context) {
        ServerPlayer caster = context.caster();
        KamuiMark mark = mark(caster).orElseThrow(); // canApply ya lo comprobo
        Vec3 to = KamuiArrival.landing(caster, mark).orElse(mark.pos()); // mismo tick, mismo sitio
        KamuiEffects.poof(caster);
        caster.teleportTo(caster.server.getLevel(mark.dimension()), to.x, to.y, to.z, mark.yaw(), mark.pitch());
        caster.resetFallDistance(); // si no, quien iba cayendo se mata al llegar
        KamuiEffects.poof(caster);
    }

    static Optional<KamuiMark> mark(ServerPlayer caster) {
        return NinjaData.get(caster).eye().kamuiMark();
    }

    /** Por que no se puede usar la marca ahora mismo, o {@code null} si se puede. Nada de esto cobra. */
    static String problem(ServerPlayer caster) {
        Optional<KamuiMark> mark = mark(caster);
        if (mark.isEmpty()) {
            return "ability.dojutsu.kamui.no_mark";
        }
        if (caster.server.getLevel(mark.get().dimension()) == null) {
            return "ability.dojutsu.kamui.lost_dimension"; // el mundo marcado ya no existe
        }
        return ChakraService.has(NinjaData.get(caster), CHAKRA) ? null : "ability.dojutsu.kamui.no_chakra";
    }

    /** Efectos de Kamui (sonido y particulas), comunes con {@link KamuiOthersAbility}. */
    static final class KamuiEffects {
        private KamuiEffects() {
        }

        /**
         * {@code kamui_tp}: {@code entity.enderman.teleport master @a[distance=..5] ~ ~ ~ 0.8 0} — a <b>tono 0</b>, que le
         * da el timbre grave y hueco, y por el canal <b>master</b> (F10/DJT-227). El datapack lo toca en el origen y en el
         * destino; por eso {@code poof} se llama dos veces.
         */
        static void poof(ServerPlayer at) {
            ServerLevel level = at.serverLevel();
            Vec3 pos = at.position();
            NinjaSfx.at(at, SoundEvents.ENDERMAN_TELEPORT, SoundSource.MASTER, 0.8F, 0.0F, 5.0D);
            level.sendParticles(ParticleTypes.PORTAL, pos.x, pos.y + 1, pos.z, 40, 0.4, 0.8, 0.4, 0.3);
        }
    }
}

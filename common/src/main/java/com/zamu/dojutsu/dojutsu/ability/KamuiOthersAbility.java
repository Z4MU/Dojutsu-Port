package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.data.state.KamuiMark;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * Kamui (Others) (Mangekyō de Obito): manda a los que tienes <b>cerca</b> al sitio marcado con {@link KamuiMarkAbility}.
 * {@code [S05]}, {@code sharingan/mangekyo/obito/kamui_others}: a todos los vivos en {@code distance 0..6} menos a ti.
 *
 * <p>Coste <b>20 chakra / +3 eye_strain</b> (exento con ojo eterno) y la espera de 300 ticks comun con {@link KamuiAbility}.
 * Sin nadie cerca no cobra.
 */
public final class KamuiOthersAbility implements EyeAbility {

    private static final double RADIUS = 6.0;

    @Override
    public int chakraCost() {
        return KamuiAbility.CHAKRA;
    }

    @Override
    public int strainCost() {
        return 3;
    }

    @Override
    public int sharedCooldownTicks(String eyeId) {
        return KamuiAbility.COOLDOWN_TICKS;
    }

    @Override
    public String sharedCooldownGroup() {
        return KamuiAbility.COOLDOWN_GROUP;
    }

    @Override
    public boolean canApply(EyeAbilityContext context) {
        return problem(context) == null;
    }

    @Override
    public String cannotApplyKey(EyeAbilityContext context) {
        return problem(context);
    }

    @Override
    public void execute(EyeAbilityContext context) {
        KamuiMark mark = KamuiAbility.mark(context.caster()).orElseThrow(); // canApply ya lo comprobo
        List<LivingEntity> targets = targets(context);
        KamuiAbility.KamuiEffects.poof(context.caster());
        for (LivingEntity target : targets) {
            target.teleportTo(mark.pos().x, mark.pos().y, mark.pos().z);
        }
    }

    private static List<LivingEntity> targets(EyeAbilityContext context) {
        ServerPlayer caster = context.caster();
        return EyeAbilityEffects.livingAround(context.level(), caster, caster.position(), RADIUS);
    }

    private static String problem(EyeAbilityContext context) {
        String problem = KamuiAbility.problem(context.caster());
        if (problem != null) {
            return problem;
        }
        ServerLevel level = context.level();
        if (KamuiAbility.mark(context.caster()).orElseThrow().dimension() != level.dimension()) {
            return "ability.dojutsu.kamui.wrong_dimension";
        }
        return targets(context).isEmpty() ? "ability.dojutsu.no_target" : null;
    }
}

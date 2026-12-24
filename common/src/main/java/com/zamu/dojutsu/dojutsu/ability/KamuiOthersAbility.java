package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.data.state.KamuiMark;
import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;

/**
 * Kamui (Others) (Mangekyō de Obito): manda a los que tienes <b>cerca</b> al sitio marcado con {@link KamuiMarkAbility}.
 * {@code [S05]}, {@code sharingan/mangekyo/obito/kamui_others}: a todos los vivos en {@code distance 0..6} menos a ti.
 *
 * <p>Coste <b>20 chakra / +3 eye_strain</b> (exento con ojo eterno) y la espera de 300 ticks comun con {@link KamuiAbility}.
 * Sin nadie cerca no cobra.
 *
 * <p>Como en el datapack, los manda <b>al punto exacto</b> aunque ahora haya piedra o lava, y tambien a otra dimension
 * (DJT-378). El dragon es la excepcion: sacarlo del End haria que su combate creara otro.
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
        return cannotApplyKey(context) == null;
    }

    @Override
    public String cannotApplyKey(EyeAbilityContext context) {
        String problem = KamuiAbility.problem(context.caster());
        if (problem != null) {
            return problem;
        }
        if (targets(context).isEmpty()) {
            return "ability.dojutsu.no_target";
        }
        return KamuiArrival.ready(context.caster(), mark(context), "kamui_others") ? null : KamuiAbility.OPENING;
    }

    @Override
    public void execute(EyeAbilityContext context) {
        KamuiMark mark = mark(context); // canApply ya lo comprobo
        ServerLevel to = context.level().getServer().getLevel(mark.dimension());
        List<LivingEntity> targets = targets(context);
        KamuiAbility.sound(context.caster());
        for (LivingEntity target : targets) {
            KamuiVfx.leaveByChest(target);
            target.stopRiding(); // montado, volveria con su montura
            target.teleportTo(to, mark.pos().x, mark.pos().y, mark.pos().z, Set.of(), target.getYRot(), target.getXRot());
            // a otra dimension una criatura llega como una entidad nueva: hay que buscarla
            if (to.getEntity(target.getUUID()) instanceof LivingEntity arrived && arrived.isAlive()) {
                KamuiVfx.arriveByChest(arrived);
            }
        }
    }

    private static KamuiMark mark(EyeAbilityContext context) {
        return KamuiAbility.mark(context.caster()).orElseThrow();
    }

    private static List<LivingEntity> targets(EyeAbilityContext context) {
        ServerPlayer caster = context.caster();
        boolean leaves = mark(context).dimension() != context.level().dimension();
        return EyeAbilityEffects.livingAround(context.level(), caster, caster.position(), RADIUS).stream()
                .filter(target -> !(leaves && target instanceof EnderDragon)).toList();
    }
}

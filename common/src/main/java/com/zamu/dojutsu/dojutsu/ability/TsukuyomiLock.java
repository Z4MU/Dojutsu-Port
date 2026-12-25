package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.jutsu.effect.PrimedStrikeManager;
import dev.architectury.event.CompoundEventResult;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.BlockEvent;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.InteractionEvent;
import dev.architectury.event.events.common.PlayerEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;

/**
 * Lo que no puede hacer quien esta atrapado en Tsukuyomi (DJT-391): pegar, usar objetos, romper o poner bloques, y lanzar o
 * encender tecnicas. <b>Lo decide el servidor</b>; los mismos avisos corren en el cliente solo para que no lo anticipe.
 *
 * <p>No guarda nada: pregunta cada vez por el estado {@link TsukuyomiEffect}, asi que el bloqueo no puede quedarse puesto
 * cuando el estado se va. Lo que la victima ya tenia encendido (Susanoo, modos, el ojo) sigue como estaba y sigue cobrando:
 * solo no puede encender ni apagar nada. Lo decidio el usuario; el datapack no bloquea nada de esto.
 */
public final class TsukuyomiLock {

    private TsukuyomiLock() {
    }

    /** Suscribe los avisos. Llamar una vez en el arranque. */
    public static void register() {
        PlayerEvent.ATTACK_ENTITY.register((player, level, target, hand, hit) -> unlessTrapped(player));
        InteractionEvent.LEFT_CLICK_BLOCK.register((player, hand, pos, face) -> unlessTrapped(player));
        InteractionEvent.RIGHT_CLICK_BLOCK.register((player, hand, pos, face) -> unlessTrapped(player));
        InteractionEvent.INTERACT_ENTITY.register((player, entity, hand) -> unlessTrapped(player));
        InteractionEvent.RIGHT_CLICK_ITEM.register((player, hand) -> isBound(player)
                ? CompoundEventResult.interruptFalse(player.getItemInHand(hand)) : CompoundEventResult.pass());
        BlockEvent.BREAK.register((level, pos, state, player, xp) -> unlessTrapped(player)); // el que ya estaba a medias
        EntityEvent.LIVING_HURT.register(TsukuyomiLock::onHurt);
    }

    /** Sin manos: en Tsukuyomi, o dentro de la bola de Chibaku Tensei (DJT-508), donde el gesto de golpear si cuenta. */
    public static boolean isBound(Player player) {
        return TsukuyomiEffect.isTrapped(player) || EntombedEffect.isEntombed(player);
    }

    private static EventResult unlessTrapped(Player player) {
        return isBound(player) ? EventResult.interruptFalse() : EventResult.pass();
    }

    /**
     * Una criatura atrapada no pega. Casi todas pegan pensando y ya estan quietas, pero algunas hacen dano solo con que las
     * toquen (slimes). Lo que lanzo antes y las explosiones si cuentan.
     */
    private static EventResult onHurt(LivingEntity target, DamageSource source, float amount) {
        return source.getDirectEntity() instanceof Mob mob && TsukuyomiEffect.isTrapped(mob) && !source.is(DamageTypeTags.IS_EXPLOSION)
                ? EventResult.interruptFalse() : EventResult.pass();
    }

    /** Si puede lanzar, encender o apagar una tecnica. Si no, se le dice por que. */
    public static boolean canUseTechniques(ServerPlayer player) {
        if (!isBound(player)) {
            return true;
        }
        player.displayClientMessage(Component.translatable(EntombedEffect.isEntombed(player) ? "ability.dojutsu.entombed" : "ability.dojutsu.trapped").withStyle(ChatFormatting.RED), true);
        return false;
    }

    /** Corta lo que estaba cargando: el arco sin disparar, el golpe armado en la mano, la mecha de un creeper. */
    static void interrupt(LivingEntity victim) {
        victim.stopUsingItem();
        if (victim instanceof ServerPlayer player) {
            PrimedStrikeManager.disarm(player);
        }
        if (victim instanceof Creeper creeper) {
            creeper.setSwellDir(-1);
        }
    }
}

package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.data.NinjaData;
import com.zamu.dojutsu.data.PlayerNinjaData;
import com.zamu.dojutsu.data.state.KamuiMark;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Kamui: marcar el sitio (Mangekyō de Obito). {@code [S05]}, {@code sharingan/mangekyo/obito/kamui_set}.
 *
 * <p>Gratis, sin espera y <b>en silencio</b>: {@code kamui_set} no tiene ni un playsound (F10/DJT-227); el aviso es el
 * mensaje. La marca nueva sustituye a la anterior y se guarda con el jugador (DJT-377).
 */
public final class KamuiMarkAbility implements EyeAbility {

    @Override
    public int chakraCost() {
        return 0;
    }

    @Override
    public int strainCost() {
        return 0;
    }

    @Override
    public void execute(EyeAbilityContext context) {
        ServerPlayer caster = context.caster();
        PlayerNinjaData data = NinjaData.get(caster);
        data.setEye(data.eye().withKamuiMark(new KamuiMark(caster.level().dimension(), caster.position(),
                caster.getYRot(), caster.getXRot())));
        caster.sendSystemMessage(Component.translatable("ability.dojutsu.kamui.marked"));
    }
}

package com.zamu.dojutsu.client;

import com.zamu.dojutsu.dojutsu.ability.TsukuyomiEffect;
import com.zamu.dojutsu.dojutsu.ability.TsukuyomiLock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;

/** Anula las teclas de moverse (DJT-389) y los clics (DJT-391) de quien esta en Tsukuyomi. La llaman
 * {@code KeyboardInputMixin} y {@code HandsMixin}. */
public final class TrappedInput {

    private TrappedInput() {
    }

    /** Si el jugador de este ordenador esta atrapado. */
    public static boolean isTrapped() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && TsukuyomiEffect.isTrapped(player);
    }

    /** Sin poder usar objetos: ademas de en Tsukuyomi, dentro de Chibaku Tensei (DJT-508), donde los golpes si salen. */
    public static boolean cannotUse() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && TsukuyomiLock.isBound(player);
    }

    public static void still(Input input) {
        if (!cannotUse()) {
            return;
        }
        input.up = input.down = input.left = input.right = false;
        input.jumping = input.shiftKeyDown = false;
        input.forwardImpulse = input.leftImpulse = 0.0F;
    }
}

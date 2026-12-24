package com.zamu.dojutsu.client;

import com.zamu.dojutsu.dojutsu.ability.TsukuyomiEffect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;

/** Anula las teclas de moverse de quien esta en Tsukuyomi (DJT-389). La llama {@code KeyboardInputMixin}. */
public final class TrappedInput {

    private TrappedInput() {
    }

    public static void still(Input input) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !TsukuyomiEffect.isTrapped(player)) {
            return;
        }
        input.up = input.down = input.left = input.right = false;
        input.jumping = input.shiftKeyDown = false;
        input.forwardImpulse = input.leftImpulse = 0.0F;
    }
}

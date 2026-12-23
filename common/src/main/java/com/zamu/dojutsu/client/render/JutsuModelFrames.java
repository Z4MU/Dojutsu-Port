package com.zamu.dojutsu.client.render;

import com.zamu.dojutsu.items.JutsuModelData;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

/**
 * Los fotogramas de un modelo 3D de jutsu (DJT-243), compartidos por los proyectiles y los visuales pegados al jugador
 * (DJT-249). Cada fotograma se crea una vez, para no fabricar un {@code ItemStack} por cuadro dibujado.
 */
final class JutsuModelFrames {

    private final Map<Integer, ItemStack> stacks = new HashMap<>();

    /** Lleva un modelo 3D de jutsu (rango 3000+), no un sprite de vanilla. */
    static boolean isWorldModel(ItemStack stack) {
        CustomModelData data = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        return data != null && JutsuModelData.isWorldModel(data.value());
    }

    /** El item con el modelo del fotograma pedido; el 0, y cualquiera de un item sin modelo 3D, es el propio item. */
    ItemStack frame(ItemStack base, int frame) {
        if (frame == 0 || !isWorldModel(base)) {
            return base;
        }
        int model = JutsuModelData.frameModelOf(base.get(DataComponents.CUSTOM_MODEL_DATA).value(), frame);
        return stacks.computeIfAbsent(model, cmd -> {
            ItemStack copy = new ItemStack(base.getItem());
            copy.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(cmd));
            return copy;
        });
    }
}

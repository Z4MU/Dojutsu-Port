package com.zamu.dojutsu.dojutsu;

import com.zamu.dojutsu.items.JutsuModelData;
import com.zamu.dojutsu.registry.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

/** Modelos 3D de las habilidades oculares (DJT-361): el item que los dibuja, para un proyectil o un visual. */
public final class EyeModels {

    private EyeModels() {
    }

    public static ItemStack of(String abilityId) {
        int model = JutsuModelData.worldModelOf(abilityId);
        if (model == 0) {
            throw new IllegalArgumentException("sin modelo 3D: " + abilityId);
        }
        ItemStack stack = new ItemStack(ModItems.JUTSU.get());
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(model));
        return stack;
    }
}

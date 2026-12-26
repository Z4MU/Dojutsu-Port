package com.zamu.dojutsu.jutsu.effect;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.zamu.dojutsu.entity.JutsuVisual;
import com.zamu.dojutsu.entity.ProjectileAnimationSpec;
import com.zamu.dojutsu.items.JutsuModelData;
import com.zamu.dojutsu.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * El modelo que sube antes que los bloques de una {@link CellStructure} y se rompe al salir ellos (DJT-407): el abanico de Ice Spear.
 *
 * <p>{@code "model"} en {@code cells}: {@code scale} (def. 1) · {@code yaw} (def. 0) · {@code heights} (los bloques de alto de cada
 * fotograma de subida, de menor a mayor) · {@code frameTicks} (lo que dura cada uno, def. 1) · {@code breakFrames} (los que van detras, con los trozos; def. 0).
 */
record CellModel(float scale, float yaw, List<Integer> heights, int breakFrames, int frameTicks) {

    private static final int BREAK_FRAME_TICKS = 2;

    /** Hasta que fotograma sube y a que tamano, para tocar justo el techo. */
    record Fit(int lastFrame, float size) {
    }

    static Optional<CellModel> parse(JsonObject cells) {
        if (!cells.has("model")) {
            return Optional.empty();
        }
        JsonObject json = GsonHelper.getAsJsonObject(cells, "model");
        List<Integer> heights = new ArrayList<>();
        for (JsonElement height : GsonHelper.getAsJsonArray(json, "heights", new JsonArray())) {
            heights.add(height.getAsInt());
        }
        if (heights.isEmpty()) {
            throw new IllegalArgumentException("model necesita heights");
        }
        return Optional.of(new CellModel(GsonHelper.getAsFloat(json, "scale", 1.0F), GsonHelper.getAsFloat(json, "yaw", 0.0F),
                List.copyOf(heights), Math.max(0, GsonHelper.getAsInt(json, "breakFrames", 0)),
                Math.max(1, GsonHelper.getAsInt(json, "frameTicks", 1))));
    }

    /** El primer fotograma que llega a esas capas, encogido si se pasa. */
    Fit fit(int layers) {
        int frame = 0;
        while (frame < heights.size() - 1 && heights.get(frame) < layers) {
            frame++;
        }
        return new Fit(frame, Math.min(1.0F, (float) layers / heights.get(frame)));
    }

    /** Sube y se queda arriba hasta que salgan los bloques. */
    void rise(ServerLevel level, String jutsuId, BlockPos base, int layers, int ticks) {
        Fit fit = fit(layers);
        // Dos ticks de mas: el cliente tarda en dibujar los bloques, y quedaria un hueco.
        show(level, jutsuId, base, fit.size(), 0, fit.lastFrame() + 1, frameTicks, ticks + 2);
    }

    /** Los trozos, con los bloques ya puestos. */
    void shatter(ServerLevel level, String jutsuId, BlockPos base, int layers, BlockState block) {
        if (breakFrames > 0) {
            show(level, jutsuId, base, Math.min(1.0F, (float) layers / heights.getLast()), heights.size(), breakFrames,
                    BREAK_FRAME_TICKS, breakFrames * BREAK_FRAME_TICKS);
        }
        Vec3 foot = Vec3.atBottomCenterOf(base);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, block), foot.x, foot.y + layers * 0.5D, foot.z,
                12 * layers, 1.2D, layers * 0.25D, 1.2D, 0.15D);
        level.playSound(null, base, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.8F, 0.8F);
    }

    private void show(ServerLevel level, String jutsuId, BlockPos base, float size, int firstFrame, int frames, int frameTicks,
            int lifetime) {
        standing(level, jutsuId, base, scale * size, yaw, firstFrame, frames, frameTicks, lifetime).show();
    }

    /** Un modelo que imita bloques, apoyado en esa casilla. Falta ponerlo en el mundo. */
    static JutsuVisual standing(ServerLevel level, String jutsuId, BlockPos base, float size, float yaw, int firstFrame, int frames,
            int frameTicks, int lifetime) {
        ItemStack stack = new ItemStack(ModItems.JUTSU.get());
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(JutsuModelData.worldModelOf(jutsuId)));
        JutsuVisual visual = JutsuVisual.create(level, stack, size,
                new ProjectileAnimationSpec(0.0F, 0.0F, 0.0F, 0.0F, frames, frameTicks), lifetime, false, 0, firstFrame,
                Vec3.atBottomCenterOf(base), yaw, null);
        visual.playOnce();
        visual.useWorldLight();
        return visual;
    }
}

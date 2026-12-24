package com.zamu.dojutsu.jutsu.effect;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.zamu.dojutsu.core.ServerTickDispatcher;
import com.zamu.dojutsu.entity.JutsuVisual;
import com.zamu.dojutsu.entity.ProjectileAnimationSpec;
import com.zamu.dojutsu.items.JutsuModelData;
import com.zamu.dojutsu.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/**
 * Un muro que sale del suelo columna a columna (F11/DJT-332), como Earth Wall. Cada columna es un modelo que sube y se para en
 * su altura; al llegar aparecen sus bloques y el modelo aguanta dos ticks mas encima, para que no parpadee.
 *
 * <p>{@code "rise"} en una {@code structure}: {@code modelScale} · {@code frameTicks} (def. 2) · {@code delays} (ticks de espera
 * de cada columna, de izquierda a derecha del muro mas ancho) · {@code tiers}: {@code affinity} desde la que vale, {@code width}
 * (impar) y {@code rows}, de la fila cercana a la lejana, con {@code height} y {@code lastFrame} (el fotograma de esa altura).
 */
public record RisingStructure(float modelScale, int frameTicks, List<Integer> delays, List<Tier> tiers) {

    /** Una fila del muro: cuanto sube y en que fotograma se para. */
    public record Row(int height, int lastFrame) {
    }

    /** El muro de una afinidad. */
    public record Tier(int affinity, int width, List<Row> rows) {
    }

    /** Una columna: su sitio en el muro, su fila y cuanto espera. */
    public record Column(int across, int row, int height, int lastFrame, int delayTicks) {
    }

    /** Lo que se atrasan las columnas impares de cada fila de detras, para que no suban a la par que las de delante. */
    private static final int BACK_ROW_DELAY = 2;

    private static final int DUST_EVERY = 2;

    static Optional<RisingStructure> parse(JsonObject params) {
        if (!params.has("rise")) {
            return Optional.empty();
        }
        JsonObject json = GsonHelper.getAsJsonObject(params, "rise");
        List<Integer> delays = new ArrayList<>();
        for (JsonElement delay : GsonHelper.getAsJsonArray(json, "delays", new JsonArray())) {
            delays.add(delay.getAsInt());
        }
        List<Tier> tiers = new ArrayList<>();
        for (JsonElement element : GsonHelper.getAsJsonArray(json, "tiers")) {
            JsonObject tier = element.getAsJsonObject();
            List<Row> rows = new ArrayList<>();
            for (JsonElement row : GsonHelper.getAsJsonArray(tier, "rows")) {
                rows.add(new Row(GsonHelper.getAsInt(row.getAsJsonObject(), "height"),
                        GsonHelper.getAsInt(row.getAsJsonObject(), "lastFrame")));
            }
            tiers.add(new Tier(GsonHelper.getAsInt(tier, "affinity", 0), GsonHelper.getAsInt(tier, "width"), List.copyOf(rows)));
        }
        if (tiers.isEmpty()) {
            throw new IllegalArgumentException("rise necesita al menos un tier");
        }
        return Optional.of(new RisingStructure(GsonHelper.getAsFloat(json, "modelScale", 1.0F),
                Math.max(1, GsonHelper.getAsInt(json, "frameTicks", 2)), List.copyOf(delays), List.copyOf(tiers)));
    }

    /** El mayor muro que permite esa afinidad; sin llegar a ninguno, el primero. */
    Tier tierFor(int affinity) {
        Tier best = tiers.get(0);
        for (Tier tier : tiers) {
            if (affinity >= tier.affinity() && tier.affinity() >= best.affinity()) {
                best = tier;
            }
        }
        return best;
    }

    List<Column> columns(Tier tier) {
        int half = tier.width() / 2;
        int middle = delays.size() / 2;
        List<Column> columns = new ArrayList<>();
        for (int row = 0; row < tier.rows().size(); row++) {
            Row shape = tier.rows().get(row);
            for (int across = -half; across <= half; across++) {
                int slot = middle + across;
                int delay = slot >= 0 && slot < delays.size() ? delays.get(slot) : 0;
                if (Math.floorMod(across, 2) == 1) {
                    delay += BACK_ROW_DELAY * row;
                }
                columns.add(new Column(across, row, shape.height(), shape.lastFrame(), delay));
            }
        }
        return columns;
    }

    /** Ticks desde que empieza una columna hasta que esta en su altura. */
    int riseTicks(Column column) {
        return column.lastFrame() * frameTicks;
    }

    /** @param near el bloque central de la fila cercana, a la altura de los pies de quien lanza */
    void raise(ServerLevel level, String jutsuId, int affinity, BlockPos near, Direction facing, Block block) {
        for (Column column : columns(tierFor(affinity))) {
            BlockPos base = near.relative(facing, column.row()).relative(facing.getClockWise(), column.across());
            Runnable rise = () -> {
                // Nunca girado con quien lanza: la luz va pintada por cara y a 90 grados no casaria con los bloques.
                showColumn(level, jutsuId, column, base, Math.floorMod(column.across() + column.row(), 2) * 180.0F);
                dust(level, base, block, riseTicks(column));
                later(riseTicks(column), () -> {
                    for (int h = 0; h < column.height(); h++) {
                        StructureEffect.place(level, base.above(h), block);
                    }
                });
            };
            if (column.delayTicks() <= 0) {
                rise.run();
            } else {
                later(column.delayTicks(), rise);
            }
        }
    }

    private void showColumn(ServerLevel level, String jutsuId, Column column, BlockPos base, float yaw) {
        int number = JutsuModelData.worldModelOf(jutsuId);
        if (number == 0) {
            return;
        }
        ItemStack model = new ItemStack(ModItems.JUTSU.get());
        model.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(number));
        int frames = column.lastFrame() + 1;
        // Todos menos el primero son de salida: suben una vez y se queda en el ultimo.
        JutsuVisual visual = JutsuVisual.create(level, model, modelScale,
                new ProjectileAnimationSpec(0.0F, 0.0F, 0.0F, 0.0F, frames, frameTicks), frames * frameTicks, false, 0, 0,
                Vec3.atBottomCenterOf(base), yaw, null);
        visual.endWith(column.lastFrame());
        visual.useWorldLight();
        visual.show();
    }

    /** Tierra y polvo al pie de la columna mientras sube (DJT-334). */
    private static void dust(ServerLevel level, BlockPos base, Block block, int ticks) {
        Vec3 foot = Vec3.atBottomCenterOf(base);
        for (int tick = 0; tick < ticks; tick += DUST_EVERY) {
            later(tick, () -> {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, block.defaultBlockState()),
                        foot.x, foot.y + 0.1D, foot.z, 6, 0.4D, 0.05D, 0.4D, 0.05D);
                level.sendParticles(ParticleTypes.DUST_PLUME, foot.x, foot.y + 0.1D, foot.z, 1, 0.4D, 0.0D, 0.4D, 0.0D);
            });
        }
    }

    private static void later(int ticks, Runnable action) {
        ServerTickDispatcher.get().scheduler().schedule(Math.max(1, ticks), action);
    }
}

package com.zamu.dojutsu.jutsu.effect;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.zamu.dojutsu.domain.eye.FlameFit;
import com.zamu.dojutsu.entity.CasterPose;
import com.zamu.dojutsu.entity.JutsuVisual;
import com.zamu.dojutsu.entity.ProjectileAnimationSpec;
import com.zamu.dojutsu.jutsu.JutsuEntry;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Lo que se ve al curar (DJT-424): {@code "layers"}, una lista de modelos y donde va cada uno.
 *
 * <p>Son entidades y visuales con su tiempo contado, sin particulas: nada se acumula. Quien los lleva encima no los ve en primera
 * persona; solo la luz de su mano.
 */
final class HealVisuals {

    /** Donde va una capa. */
    enum On {
        /** En la mano de quien lanza. */
        HAND,
        /** En la cara de quien lanza, siguiendo a la cabeza. */
        FACE,
        /** Pegada al cuerpo de quien lanza. */
        CASTER,
        /** Pegada al cuerpo de cada curado. */
        HEALED,
        /** Donde toca la mirada al paciente. */
        TOUCH,
        /** En el suelo, bajo quien lanza. */
        GROUND
    }

    /**
     * @param of     que modelo, por el id con el que esta en {@code JutsuModelData}
     * @param ticks  cuanto dura
     * @param raw    el resto: {@code animation}, {@code sprout} y {@code wither} (ticks que tarda en brotar y en menguar),
     *               {@code pose}, y lo de {@link VfxPlacement}
     */
    record Layer(On on, String of, float scale, int ticks, JsonObject raw) {
    }

    private HealVisuals() {
    }

    static List<Layer> parse(JsonObject json) {
        List<Layer> layers = new ArrayList<>();
        GsonHelper.getAsJsonArray(json, "layers", new JsonArray()).forEach(element -> {
            JsonObject raw = element.getAsJsonObject();
            layers.add(new Layer(On.valueOf(GsonHelper.getAsString(raw, "on").toUpperCase(Locale.ROOT)), GsonHelper.getAsString(raw, "of"),
                    GsonHelper.getAsFloat(raw, "scale", 1.0F), GsonHelper.getAsInt(raw, "ticks", 30), raw));
        });
        return List.copyOf(layers);
    }

    /** Las del lanzamiento: todas menos {@link On#TOUCH}, que sale con cada pulso. */
    static void play(ServerLevel level, LivingEntity caster, List<LivingEntity> healed, JutsuEntry jutsu, List<Layer> layers) {
        for (Layer layer : layers) {
            switch (layer.on()) {
                case HAND, FACE -> attach(caster, jutsu, layer);
                case CASTER -> stick(level, caster, caster, layer);
                case HEALED -> healed.forEach(target -> stick(level, caster, target, layer));
                case GROUND -> {
                    JutsuVisual visual = JutsuVisual.create(level, model(layer), layer.scale(), ProjectileAnimationSpec.parse(layer.raw()), layer.ticks(),
                            false, GsonHelper.getAsInt(layer.raw(), "introFrames", 0), 0,
                            caster.position().add(0.0D, GsonHelper.getAsDouble(layer.raw(), "offsetY", 0.0D), 0.0D), caster.getYRot(), null);
                    visual.show();
                }
                case TOUCH -> { }
            }
        }
    }

    /** La mancha de luz de un pulso, donde toca. */
    static void touch(ServerLevel level, LivingEntity caster, LivingEntity target, List<Layer> layers) {
        for (Layer layer : layers) {
            if (layer.on() == On.TOUCH) {
                JutsuVisual.create(level, model(layer), layer.scale(), ProjectileAnimationSpec.parse(layer.raw()), layer.ticks(), true, 0, 0,
                        AimedTarget.touch(caster, target), caster.getYRot() + 180.0F, target).show();
            }
        }
    }

    /** Apaga lo que sigue encendido en la mano al cortar una cura seguida. */
    static void stop(ServerPlayer caster, JutsuEntry jutsu, List<Layer> layers) {
        for (Layer layer : layers) {
            if (layer.on() == On.HAND || layer.on() == On.FACE) {
                AttachedVisualService.stop(caster, key(jutsu, layer));
            }
        }
    }

    private static void attach(LivingEntity caster, JutsuEntry jutsu, Layer layer) {
        if (caster instanceof ServerPlayer player) {
            AttachedVisualService.start(player, key(jutsu, layer), new AttachedVisual(layer.on() == On.HAND ? VfxAttach.HAND : VfxAttach.FACE,
                    model(layer), "", VfxPlacement.parse(layer.raw(), layer.scale()), ProjectileAnimationSpec.parse(layer.raw()), layer.ticks()));
        }
    }

    private static void stick(ServerLevel level, LivingEntity caster, LivingEntity host, Layer layer) {
        JutsuVisual visual = JutsuVisual.create(level, model(modelFor(layer, host)), layer.scale(), ProjectileAnimationSpec.parse(layer.raw()), layer.ticks(), false, 0, 0,
                host.position(), host.getYRot(), host);
        visual.follow(host);
        visual.sprout(GsonHelper.getAsInt(layer.raw(), "sprout", 5));
        visual.witherAtEnd(GsonHelper.getAsInt(layer.raw(), "wither", 6));
        if (layer.raw().has("pose")) {
            visual.pose(caster, CasterPose.valueOf(GsonHelper.getAsString(layer.raw(), "pose").toUpperCase(Locale.ROOT)), layer.ticks());
        }
        visual.show();
    }

    private static String key(JutsuEntry jutsu, Layer layer) {
        return jutsu.id() + "_" + layer.on().name().toLowerCase(Locale.ROOT);
    }

    /** {@code "ofBeast"}: el modelo para un cuerpo que no va de pie, como el de una vaca. */
    private static String modelFor(Layer layer, LivingEntity host) {
        return FlameFit.isUpright(host.getBbWidth(), host.getBbHeight()) ? layer.of() : GsonHelper.getAsString(layer.raw(), "ofBeast", layer.of());
    }

    private static ItemStack model(Layer layer) {
        return model(layer.of());
    }

    private static ItemStack model(String id) {
        return ProjectileEffect.worldModelStack(id, "minecraft:air");
    }
}

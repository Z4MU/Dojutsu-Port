package com.zamu.dojutsu.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.zamu.dojutsu.entity.GroundCracks;
import com.zamu.dojutsu.entity.JutsuVisual;
import com.zamu.dojutsu.entity.RockSwarm;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;

/** Dibuja las rocas de Chibaku Tensei y las grietas del suelo (DJT-507). Con la luz del sitio: imitan bloques. */
final class RockSwarmRenderer {

    /** A menos de estos bloques de la camara no se dibuja una roca: a quien sube le taparia la vista. */
    private static final double NEAR = 1.6D;
    private static final int CRACK_OPEN = 14;
    private static final int CRACK_FADE = 20;
    /** Por encima del suelo, para que no parpadeen con el. */
    private static final float LIFT = 0.02F;
    /** Cuanto escalon se busca hacia arriba y hacia abajo. */
    private static final int STEPS = 4;
    private static final int CRACK_RGB = 0x1E1810;

    private RockSwarmRenderer() {
    }

    static void draw(JutsuVisual visual, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, ItemRenderer items,
            JutsuModelFrames frames, Vec3 camera) {
        float age = visual.tickCount + partialTick;
        RockSwarm swarm = visual.rockSwarm();
        MultiBufferSource unshaded = new UnshadedBuffers(buffers);
        for (int i = 0; i < swarm.count(); i++) {
            RockSwarm.Rock rock = swarm.rock(i, visual.getId(), age);
            if (rock == null || rock.size() <= 0.02F || visual.position().add(rock.at()).distanceToSqr(camera) < NEAR * NEAR) {
                continue;
            }
            poseStack.pushPose();
            poseStack.translate(rock.at().x, rock.at().y, rock.at().z);
            poseStack.mulPose(Axis.YP.rotationDegrees(rock.turn()));
            poseStack.mulPose(Axis.XP.rotationDegrees(rock.turn() * 0.6F));
            poseStack.scale(rock.size(), rock.size(), rock.size());
            items.renderStatic(frames.frame(visual.model(), rock.shape()), ItemDisplayContext.GROUND, light, OverlayTexture.NO_OVERLAY, poseStack, unshaded,
                    visual.level(), visual.getId());
            poseStack.popPose();
        }
        if (visual.crackRadius() > 0.0F) {
            drawCracks(visual, age, poseStack, buffers, light);
        }
    }

    private static void drawCracks(JutsuVisual visual, float age, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float open = Math.min(1.0F, age / CRACK_OPEN);
        float fade = Mth.clamp((visual.lifetime() - age) / CRACK_FADE, 0.0F, 1.0F);
        float bright = 0.25F + 0.75F * Math.max(LightTexture.block(light), LightTexture.sky(light)) / 15.0F;
        int alpha = (int) (230.0F * fade);
        int red = (int) ((CRACK_RGB >> 16 & 0xFF) * bright);
        int green = (int) ((CRACK_RGB >> 8 & 0xFF) * bright);
        int blue = (int) ((CRACK_RGB & 0xFF) * bright);
        VertexConsumer lines = buffers.getBuffer(RenderType.debugQuads());
        Matrix4f pose = poseStack.last().pose();
        for (GroundCracks.Piece piece : GroundCracks.of(visual.getId(), visual.crackRadius())) {
            if (piece.part() > open) {
                continue;
            }
            float ground = ground(visual, (piece.x0() + piece.x1()) / 2.0F, (piece.z0() + piece.z1()) / 2.0F);
            if (Float.isNaN(ground)) {
                continue;
            }
            float dx = piece.x1() - piece.x0();
            float dz = piece.z1() - piece.z0();
            float length = Mth.sqrt(dx * dx + dz * dz);
            float sx = -dz / length / 2.0F;
            float sz = dx / length / 2.0F;
            float y = ground + LIFT;
            lines.addVertex(pose, piece.x0() + sx * piece.wide0(), y, piece.z0() + sz * piece.wide0()).setColor(red, green, blue, alpha);
            lines.addVertex(pose, piece.x1() + sx * piece.wide1(), y, piece.z1() + sz * piece.wide1()).setColor(red, green, blue, alpha);
            lines.addVertex(pose, piece.x1() - sx * piece.wide1(), y, piece.z1() - sz * piece.wide1()).setColor(red, green, blue, alpha);
            lines.addVertex(pose, piece.x0() - sx * piece.wide0(), y, piece.z0() - sz * piece.wide0()).setColor(red, green, blue, alpha);
        }
    }

    /** La altura del suelo en ese punto respecto del dibujo, o NaN si no lo hay cerca. */
    private static float ground(JutsuVisual visual, float x, float z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int top = Mth.floor(visual.getY()) + STEPS;
        for (int y = top; y >= top - STEPS * 2; y--) {
            pos.set(visual.getX() + x, y, visual.getZ() + z);
            VoxelShape shape = visual.level().getBlockState(pos).getCollisionShape(visual.level(), pos);
            if (!shape.isEmpty()) {
                return y == top ? Float.NaN : (float) (y + shape.max(net.minecraft.core.Direction.Axis.Y) - visual.getY());
            }
        }
        return Float.NaN;
    }
}

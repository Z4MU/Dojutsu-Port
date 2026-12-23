package com.zamu.dojutsu.client.screen;

import com.zamu.dojutsu.client.ClientEyeLooks;
import com.zamu.dojutsu.client.EyeAlignment;
import com.zamu.dojutsu.client.render.EyeOverlayLayer;
import com.zamu.dojutsu.dojutsu.EyePlacement;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * Editor de la posicion del dojutsu en la cara (F11/DJT-237). A la izquierda, la cara de la skin ampliada, donde se
 * arrastran los ojos; a la derecha, el jugador entero siguiendo al raton, que es como lo veran los demas.
 *
 * <p>Los dos ojos se mueven a la vez, en espejo. <b>Solo cliente</b>: al cerrar guarda en la config y avisa al servidor.
 */
public final class EyeAlignScreen extends Screen {

    /** Paso de todos los ajustes: un cuarto de pixel de skin. */
    private static final float STEP = 0.25F;

    /** Ojo de muestra para quien no lleva ninguno encendido. */
    private static final String SAMPLE = "sharingan_3";

    private static final int TOP = 40;
    private static final int COLOR_FRAME = 0xFF000000;
    private static final int COLOR_GRID = 0x30000000;

    private final Screen parent;
    private List<PlacementSlider> sliders = List.of();
    private int cell;
    private int faceX;
    private boolean dragging;

    public EyeAlignScreen(Screen parent) {
        super(Component.translatable("screen.dojutsu.eye_align"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        EyeAlignment.setPreview(SAMPLE);
        int face = (int) EyePlacement.FACE;
        cell = Math.max(6, Math.min(this.height - TOP - 66, this.width / 2 - 20) / face);
        faceX = this.width / 4 - cell * face / 2;

        int y = this.height - 54;
        int width = Math.min(150, (this.width - 20) / 3);
        int left = this.width / 2 - (width * 3 + 8) / 2;
        EyePlacement now = EyeAlignment.current();
        sliders = List.of(
                new PlacementSlider(left, y, width, "separation", 0.25F, 3.75F, EyePlacement::offsetX,
                        v -> new EyePlacement(v, now().centerY(), now().size())),
                new PlacementSlider(left + width + 4, y, width, "height", 0.25F, 7.75F, EyePlacement::centerY,
                        v -> new EyePlacement(now().offsetX(), v, now().size())),
                new PlacementSlider(left + (width + 4) * 2, y, width, "size", EyePlacement.MIN_SIZE,
                        EyePlacement.MAX_SIZE, EyePlacement::size,
                        v -> new EyePlacement(now().offsetX(), now().centerY(), v)));
        sliders.forEach(this::addRenderableWidget);
        change(now);
        addRenderableWidget(Button.builder(Component.translatable("screen.dojutsu.hud_editor.reset"),
                        button -> change(EyePlacement.DEFAULT))
                .bounds(this.width / 2 - 104, this.height - 28, 100, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                .bounds(this.width / 2 + 4, this.height - 28, 100, 20).build());
    }

    private static EyePlacement now() {
        return EyeAlignment.current();
    }

    private void change(EyePlacement placement) {
        EyeAlignment.set(placement);
        sliders.forEach(PlacementSlider::sync); // los limites dependen unos de otros: al crecer, el ojo se aparta
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick); // primero: desenfoca el fondo (ver HudEditorScreen)
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 12, 0xFFFFFF);
        graphics.drawCenteredString(this.font, Component.translatable("screen.dojutsu.eye_align.hint"),
                this.width / 2, 25, 0xAAAAAA);
        if (this.minecraft.player == null) {
            return;
        }
        drawFace(graphics);
        int half = this.width / 2;
        int bottom = this.height - 62;
        int scale = (bottom - TOP) * 2 / 5; // el jugador mide 1.8 bloques: cabe con algo de aire
        InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, half, TOP, this.width, bottom, scale, 0.0625F,
                mouseX, mouseY, this.minecraft.player);
    }

    private void drawFace(GuiGraphics graphics) {
        int size = cell * (int) EyePlacement.FACE;
        graphics.fill(faceX - 2, TOP - 2, faceX + size + 2, TOP + size + 2, COLOR_FRAME);
        // Sin la capa exterior de la skin: el pelo o una capucha taparian justo lo que se quiere alinear.
        PlayerFaceRenderer.draw(graphics, this.minecraft.player.getSkin().texture(), faceX, TOP, size, false, false);
        for (int i = 1; i < EyePlacement.FACE; i++) {
            graphics.fill(faceX + i * cell, TOP, faceX + i * cell + 1, TOP + size, COLOR_GRID);
            graphics.fill(faceX, TOP + i * cell, faceX + size, TOP + i * cell + 1, COLOR_GRID);
        }
        ClientEyeLooks.Look look = ClientEyeLooks.get(this.minecraft.player.getUUID());
        EyeOverlayLayer.textureOf(look != null ? look.texture() : SAMPLE).ifPresent(texture -> {
            EyePlacement eye = now();
            int side = Math.round(eye.size() * cell);
            int y = TOP + Math.round((eye.centerY() - eye.size() / 2.0F) * cell);
            for (int sign = -1; sign <= 1; sign += 2) {
                float center = EyePlacement.FACE / 2.0F + sign * eye.offsetX();
                graphics.blit(texture, faceX + Math.round((center - eye.size() / 2.0F) * cell), y, side, side,
                        0.0F, 0.0F, 64, 64, 64, 64);
            }
        });
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        int size = cell * (int) EyePlacement.FACE;
        if (button != 0 || mouseX < faceX || mouseX > faceX + size || mouseY < TOP || mouseY > TOP + size) {
            return false;
        }
        dragging = true;
        moveTo(mouseX, mouseY);
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (!dragging) {
            return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        }
        moveTo(mouseX, mouseY);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    /** Lleva al raton el ojo de ese lado de la cara; el otro lo sigue en espejo. */
    private void moveTo(double mouseX, double mouseY) {
        float x = (float) (mouseX - faceX) / cell - EyePlacement.FACE / 2.0F;
        change(new EyePlacement(snap(Math.abs(x)), snap((float) (mouseY - TOP) / cell), now().size()));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double deltaX, double deltaY) {
        change(new EyePlacement(now().offsetX(), now().centerY(), now().size() + (float) Math.signum(deltaY) * STEP));
        return true;
    }

    private static float snap(float value) {
        return Math.round(value / STEP) * STEP;
    }

    @Override
    public void onClose() {
        EyeAlignment.save();
        this.minecraft.setScreen(parent);
    }

    @Override
    public void removed() {
        EyeAlignment.setPreview(null);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Un ajuste fino. Tambien se mueve con las flechas del teclado. */
    private final class PlacementSlider extends AbstractSliderButton {

        private final String key;
        private final float min;
        private final float max;
        private final ToDoubleFunction<EyePlacement> reader;
        private final Function<Float, EyePlacement> writer;

        PlacementSlider(int x, int y, int width, String key, float min, float max,
                ToDoubleFunction<EyePlacement> reader, Function<Float, EyePlacement> writer) {
            super(x, y, width, 20, CommonComponents.EMPTY, 0.0D);
            this.key = key;
            this.min = min;
            this.max = max;
            this.reader = reader;
            this.writer = writer;
        }

        void sync() {
            this.value = (reader.applyAsDouble(now()) - min) / (max - min);
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable("screen.dojutsu.eye_align." + key,
                    String.format(Locale.ROOT, "%.2f", reader.applyAsDouble(now()))));
        }

        @Override
        protected void applyValue() {
            change(writer.apply(snap((float) (min + this.value * (max - min)))));
        }
    }
}

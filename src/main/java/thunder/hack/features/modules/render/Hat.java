package thunder.hack.features.modules.render;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.joml.Matrix4f;
import thunder.hack.core.manager.client.ModuleManager;
import thunder.hack.features.modules.Module;
import thunder.hack.features.modules.client.HudEditor;
import thunder.hack.setting.Setting;
import thunder.hack.setting.impl.ColorSetting;
import thunder.hack.utility.render.Render2DEngine;
import java.awt.Color;

public class Hat extends Module {
    public Setting<Boolean> autoOffset = new Setting<>("AutoOffset", false);
    public Setting<Boolean> syncColor = new Setting<>("SyncColor", true);
    public Setting<ColorSetting> color = new Setting<>("Color", new ColorSetting(new Color(10, 255, 135, 255)), v -> !syncColor.getValue());
    public Setting<Mode> mode = new Setting<>("Mode", Mode.ALL);

    public enum Mode {
        SELF,
        ALL,
        PLAYERS
    }

    public Hat() {
        super("Hat", Category.RENDER);
    }

    public void renderHat(MatrixStack stack, Entity entity) {
        if (mode.getValue() == Mode.SELF && entity != mc.player) return;
        if (mode.getValue() == Mode.PLAYERS && !(entity instanceof PlayerEntity)) return;

        Matrix4f modelMatrix = stack.peek().getPositionMatrix();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);

        float radius = 0.6f;
        int steps = 72;
        double angleStep = (Math.PI * 2) / steps;
        Color customHatColor = color.getValue().getColorObject();
        float offset = getYOffset(entity);

        for (int i = 0; i < steps; i++) {
            float x1 = (float) (Math.cos(i * angleStep) * radius);
            float z1 = (float) (Math.sin(i * angleStep) * radius);
            float x2 = (float) (Math.cos((i + 1) * angleStep) * radius);
            float z2 = (float) (Math.sin((i + 1) * angleStep) * radius);

            Color apexColor = getHatColor((i + 0.5f) / steps, customHatColor);
            Color baseColor1 = getHatColor((float) i / steps, customHatColor);
            Color baseColor2 = getHatColor((float) (i + 1) / steps, customHatColor);

            buffer.vertex(modelMatrix, 0.0f, offset + 0.3f, 0.0f).color(apexColor.getRGB());
            buffer.vertex(modelMatrix, x1, offset, z1).color(baseColor1.getRGB());
            buffer.vertex(modelMatrix, x2, offset, z2).color(baseColor2.getRGB());
        }

        BufferRenderer.drawWithGlobalProgram(buffer.end());
        RenderSystem.lineWidth(2.0f);
        buffer = tessellator.begin(VertexFormat.DrawMode.DEBUG_LINE_STRIP, VertexFormats.POSITION_COLOR);

        for (int i = 0; i <= steps; i++) {
            float x = (float) (Math.cos(i * angleStep) * radius);
            float z = (float) (Math.sin(i * angleStep) * radius);
            Color rimColor = getHatColor((float) i / steps, customHatColor);
            buffer.vertex(modelMatrix, x, offset, z).color(rimColor.getRGB());
        }

        BufferRenderer.drawWithGlobalProgram(buffer.end());
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    public static float getYOffset(Entity entity) {
        float offset = entity.getHeight() + 0.1f;
        if (ModuleManager.hat != null && ModuleManager.hat.autoOffset.getValue()) {
            if (entity instanceof LivingEntity livingEntity && !livingEntity.getEquippedStack(EquipmentSlot.HEAD).isEmpty()) {
                offset += 0.15f;
            }
        }
        return offset;
    }

    private Color getHatColor(float fraction, Color fallback) {
        if (!syncColor.getValue()) return fallback;
        float normalized = fraction % 1f;
        if (normalized < 0f) normalized++;
        return Render2DEngine.TwoColoreffect(HudEditor.hcolor1.getValue().getColorObject(), HudEditor.acolor.getValue().getColorObject(), HudEditor.colorSpeed.getValue(), normalized * 360f);
    }
}
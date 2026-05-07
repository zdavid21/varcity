package hack.skate.client.features.impl.render;

import hack.skate.client.Skate;
import hack.skate.client.event.Subscribe;
import hack.skate.client.event.impl.EventRender3D;
import hack.skate.client.features.Category;
import hack.skate.client.features.Feature;
import hack.skate.client.features.impl.combat.Marius;
import hack.skate.client.features.impl.combat.MariusAssist;
import hack.skate.client.features.impl.player.Nuker;
import hack.skate.client.features.settings.impl.BoolSetting;
import hack.skate.client.features.settings.impl.FloatSetting;
import hack.skate.client.features.settings.impl.IntSetting;
import hack.skate.client.config.ColorConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.awt.Color;
import java.util.ArrayList;

public class RenderTargets extends Feature {
    
    // General settings
    private final FloatSetting lineWidth = new FloatSetting("Line Width", 2.0f, 0.5f, 5.0f, 0.5f);
    private final IntSetting colorRed = new IntSetting("Red", ColorConfig.PRIMARY_ACCENT.getRed(), 0, 255);
    private final IntSetting colorGreen = new IntSetting("Green", ColorConfig.PRIMARY_ACCENT.getGreen(), 0, 255);
    private final IntSetting colorBlue = new IntSetting("Blue", ColorConfig.PRIMARY_ACCENT.getBlue(), 0, 255);
    private final IntSetting colorAlpha = new IntSetting("Alpha", 150, 0, 255);
    
    // Feature toggles
    private final BoolSetting renderNuker = new BoolSetting("Nuker Blocks", true);
    private final BoolSetting renderAimAssist = new BoolSetting("Aim Assist Target", true);
    private final BoolSetting renderTriggerBot = new BoolSetting("TriggerBot Target", true);
    
    // Animation settings
    private final BoolSetting pulse = new BoolSetting("Pulse Animation", true);
    private final FloatSetting pulseSpeed = new FloatSetting("Pulse Speed", 2.0f, 0.5f, 5.0f, 0.5f);
    private final BoolSetting spin = new BoolSetting("Spin Animation", true);
    private final FloatSetting spinSpeed = new FloatSetting("Spin Speed", 1.0f, 0.5f, 3.0f, 0.5f);
    
    public RenderTargets() {
        super("RenderTargets", "Renders targets for combat and utility features", -1, Category.RENDER);
    }
    
    @Subscribe
    public void onRender3D(EventRender3D event) {
        if (mc.player == null || mc.world == null) return;
        
        float time = (System.currentTimeMillis() % 2000) / 2000.0f;
        
        // Render Nuker blocks
        if (renderNuker.getValue()) {
            Nuker nuker = Skate.featureManager.getFeatureByClass(Nuker.class);
            if (nuker != null && nuker.isEnabled()) {
                ArrayList<BlockPos> blocks = nuker.getBreakingPositions();
                if (blocks != null) {
                    for (BlockPos pos : blocks) {
                        renderBlock(event, pos, time);
                    }
                }
            }
        }
        
        // Render AimAssist target
        if (renderAimAssist.getValue()) {
            MariusAssist aimAssist = Skate.featureManager.getFeatureByClass(MariusAssist.class);
            if (aimAssist != null && aimAssist.isEnabled()) {
                LivingEntity target = aimAssist.getTarget();
                if (target != null) {
                    renderEntity(event, target, time, false);
                }
            }
        }
        
        // Render TriggerBot target
        if (renderTriggerBot.getValue()) {
            Marius triggerBot = Skate.featureManager.getFeatureByClass(Marius.class);
            if (triggerBot != null && triggerBot.isEnabled()) {
                PlayerEntity target = triggerBot.getCurrentTarget();
                if (target != null) {
                    boolean readyToAttack = mc.player.getAttackCooldownProgress(0.0f) >= 0.9f;
                    renderEntity(event, target, time, readyToAttack);
                }
            }
        }
    }
    
    private void renderBlock(EventRender3D event, BlockPos pos, float time) {
        MatrixStack matrices = event.getMatrices();
        Camera camera = mc.gameRenderer.getCamera();
        Vec3d cameraPos = camera.getPos();
        
        matrices.push();
        matrices.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
        
        float pulseValue = pulse.getValue() ? 
                (float) (Math.sin(time * Math.PI * 2 * pulseSpeed.getValue()) * 0.5 + 0.5) : 0.5f;
        float expand = pulse.getValue() ? pulseValue * 0.05f : 0.0f;
        
        Box box = new Box(pos).expand(expand);
        
        int alpha = pulse.getValue() ? 
                (int) (colorAlpha.getValue() * (0.5f + pulseValue * 0.5f)) : 
                colorAlpha.getValue();
        
        Color color = new Color(colorRed.getValue(), colorGreen.getValue(), colorBlue.getValue(), alpha);
        
        drawBox(matrices, box, color);
        
        matrices.pop();
    }
    
    private void renderEntity(EventRender3D event, LivingEntity entity, float time, boolean triggerReady) {
        MatrixStack matrices = event.getMatrices();
        Camera camera = mc.gameRenderer.getCamera();
        Vec3d cameraPos = camera.getPos();
        
        matrices.push();
        matrices.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
        
        Box box = entity.getBoundingBox();
        
        float pulseValue = pulse.getValue() ? 
                (float) (Math.sin(time * Math.PI * 4 * pulseSpeed.getValue()) * 0.5 + 0.5) : 0.5f;
        float expand = pulse.getValue() ? pulseValue * 0.1f : 0.0f;
        box = box.expand(expand);
        
        // Red color for trigger ready, otherwise use custom color
        Color baseColor = triggerReady ? 
                new Color(255, 50, 50) : 
                new Color(colorRed.getValue(), colorGreen.getValue(), colorBlue.getValue());
        
        int alpha = pulse.getValue() ? 
                (int) (colorAlpha.getValue() * (0.5f + pulseValue * 0.5f)) : 
                colorAlpha.getValue();
        
        Color color = new Color(baseColor.getRed(), baseColor.getGreen(), baseColor.getBlue(), alpha);
        
        drawBox(matrices, box, color);
        
        // Draw spinning circle if enabled
        if (spin.getValue()) {
            Vec3d center = box.getCenter();
            float angle = time * 360.0f * spinSpeed.getValue();
            float radius = 0.3f + (pulse.getValue() ? pulseValue * 0.1f : 0.0f);
            drawSpinningCircle(matrices, center, radius, angle, color);
        }
        
        // Draw crosshair for trigger bot
        if (triggerReady) {
            Vec3d center = box.getCenter();
            drawCrosshair(matrices, center, 0.3f, color);
        }
        
        matrices.pop();
    }
    
    private void drawBox(MatrixStack matrices, Box box, Color color) {
        // Set render state BEFORE building buffer
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
        RenderSystem.lineWidth(lineWidth.getValue());
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        
        float r = color.getRed() / 255f;
        float g = color.getGreen() / 255f;
        float b = color.getBlue() / 255f;
        float a = color.getAlpha() / 255f;
        
        // Bottom face
        buffer.vertex(matrix, (float) box.minX, (float) box.minY, (float) box.minZ).color(r, g, b, a);
        buffer.vertex(matrix, (float) box.maxX, (float) box.minY, (float) box.minZ).color(r, g, b, a);
        buffer.vertex(matrix, (float) box.maxX, (float) box.minY, (float) box.minZ).color(r, g, b, a);
        buffer.vertex(matrix, (float) box.maxX, (float) box.minY, (float) box.maxZ).color(r, g, b, a);
        buffer.vertex(matrix, (float) box.maxX, (float) box.minY, (float) box.maxZ).color(r, g, b, a);
        buffer.vertex(matrix, (float) box.minX, (float) box.minY, (float) box.maxZ).color(r, g, b, a);
        buffer.vertex(matrix, (float) box.minX, (float) box.minY, (float) box.maxZ).color(r, g, b, a);
        buffer.vertex(matrix, (float) box.minX, (float) box.minY, (float) box.minZ).color(r, g, b, a);
        
        // Top face
        buffer.vertex(matrix, (float) box.minX, (float) box.maxY, (float) box.minZ).color(r, g, b, a);
        buffer.vertex(matrix, (float) box.maxX, (float) box.maxY, (float) box.minZ).color(r, g, b, a);
        buffer.vertex(matrix, (float) box.maxX, (float) box.maxY, (float) box.minZ).color(r, g, b, a);
        buffer.vertex(matrix, (float) box.maxX, (float) box.maxY, (float) box.maxZ).color(r, g, b, a);
        buffer.vertex(matrix, (float) box.maxX, (float) box.maxY, (float) box.maxZ).color(r, g, b, a);
        buffer.vertex(matrix, (float) box.minX, (float) box.maxY, (float) box.maxZ).color(r, g, b, a);
        buffer.vertex(matrix, (float) box.minX, (float) box.maxY, (float) box.maxZ).color(r, g, b, a);
        buffer.vertex(matrix, (float) box.minX, (float) box.maxY, (float) box.minZ).color(r, g, b, a);
        
        // Vertical edges
        buffer.vertex(matrix, (float) box.minX, (float) box.minY, (float) box.minZ).color(r, g, b, a);
        buffer.vertex(matrix, (float) box.minX, (float) box.maxY, (float) box.minZ).color(r, g, b, a);
        buffer.vertex(matrix, (float) box.maxX, (float) box.minY, (float) box.minZ).color(r, g, b, a);
        buffer.vertex(matrix, (float) box.maxX, (float) box.maxY, (float) box.minZ).color(r, g, b, a);
        buffer.vertex(matrix, (float) box.maxX, (float) box.minY, (float) box.maxZ).color(r, g, b, a);
        buffer.vertex(matrix, (float) box.maxX, (float) box.maxY, (float) box.maxZ).color(r, g, b, a);
        buffer.vertex(matrix, (float) box.minX, (float) box.minY, (float) box.maxZ).color(r, g, b, a);
        buffer.vertex(matrix, (float) box.minX, (float) box.maxY, (float) box.maxZ).color(r, g, b, a);
        
        BufferRenderer.drawWithGlobalProgram(buffer.end());
        
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        RenderSystem.lineWidth(1.0f); // Reset to default
    }
    
    private void drawSpinningCircle(MatrixStack matrices, Vec3d center, float radius, float angle, Color color) {
        // Set render state BEFORE building buffer
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
        RenderSystem.lineWidth(lineWidth.getValue());
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        
        float r = color.getRed() / 255f;
        float g = color.getGreen() / 255f;
        float b = color.getBlue() / 255f;
        float a = color.getAlpha() / 255f;
        
        int segments = 16;
        for (int i = 0; i < segments; i++) {
            float a1 = (float) Math.toRadians(angle + (i * 360.0f / segments));
            float a2 = (float) Math.toRadians(angle + ((i + 1) * 360.0f / segments));
            
            float x1 = (float) (center.x + Math.cos(a1) * radius);
            float z1 = (float) (center.z + Math.sin(a1) * radius);
            float x2 = (float) (center.x + Math.cos(a2) * radius);
            float z2 = (float) (center.z + Math.sin(a2) * radius);
            
            buffer.vertex(matrix, x1, (float) center.y, z1).color(r, g, b, a);
            buffer.vertex(matrix, x2, (float) center.y, z2).color(r, g, b, a);
        }
        
        BufferRenderer.drawWithGlobalProgram(buffer.end());
        
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        RenderSystem.lineWidth(1.0f); // Reset to default
    }
    
    private void drawCrosshair(MatrixStack matrices, Vec3d center, float size, Color color) {
        // Set render state BEFORE building buffer
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
        RenderSystem.lineWidth(lineWidth.getValue());
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        
        float r = color.getRed() / 255f;
        float g = color.getGreen() / 255f;
        float b = color.getBlue() / 255f;
        float a = color.getAlpha() / 255f;
        
        // Horizontal
        buffer.vertex(matrix, (float) (center.x - size), (float) center.y, (float) center.z).color(r, g, b, a);
        buffer.vertex(matrix, (float) (center.x + size), (float) center.y, (float) center.z).color(r, g, b, a);
        
        // Vertical
        buffer.vertex(matrix, (float) center.x, (float) (center.y - size), (float) center.z).color(r, g, b, a);
        buffer.vertex(matrix, (float) center.x, (float) (center.y + size), (float) center.z).color(r, g, b, a);
        
        BufferRenderer.drawWithGlobalProgram(buffer.end());
        
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        RenderSystem.lineWidth(1.0f); // Reset to default
    }
}

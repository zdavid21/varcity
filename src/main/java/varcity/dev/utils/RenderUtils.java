package varcity.dev.utils;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.VertexSorter;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import java.awt.*;

/**
 * Ported from your {@code varcity2} client.
 * This is the renderer that makes the ClickGUI corners look correct.
 */
public final class RenderUtils implements Imports {
    private RenderUtils() {}

    public static VertexSorter vertexSorter;
    public static boolean rendering3D = true;

    public static void unscaledProjection() {
        vertexSorter = RenderSystem.getVertexSorting();
        RenderSystem.setProjectionMatrix(
                new Matrix4f().setOrtho(0, mc.getWindow().getFramebufferWidth(), mc.getWindow().getFramebufferHeight(), 0, 1000, 21000),
                VertexSorter.BY_Z
        );
        rendering3D = false;
    }

    public static void scaledProjection() {
        RenderSystem.setProjectionMatrix(
                new Matrix4f().setOrtho(
                        0,
                        (float) (mc.getWindow().getFramebufferWidth() / mc.getWindow().getScaleFactor()),
                        (float) (mc.getWindow().getFramebufferHeight() / mc.getWindow().getScaleFactor()),
                        0,
                        1000,
                        21000
                ),
                vertexSorter
        );
        rendering3D = true;
    }

    public static void renderRoundedQuad(MatrixStack matrices, Color c, double x, double y, double x2, double y2, double corner1, double corner2, double corner3, double corner4, double samples) {
        int color = c.getRGB();
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        float a = (float) (color >> 24 & 255) / 255.0F;
        float r = (float) (color >> 16 & 255) / 255.0F;
        float g = (float) (color >> 8 & 255) / 255.0F;
        float b = (float) (color & 255) / 255.0F;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);

        renderRoundedQuadInternal(matrix, r, g, b, a, x, y, x2, y2, corner1, corner2, corner3, corner4, samples);

        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    public static void renderRoundedQuad(MatrixStack matrices, Color c, double x, double y, double x2, double y2, double rad, double samples) {
        renderRoundedQuad(matrices, c, x, y, x2, y2, rad, rad, rad, rad, samples);
    }

    public static void renderCircle(MatrixStack matrices, Color c, double originX, double originY, double rad, int segments) {
        int segments1 = MathHelper.clamp(segments, 4, 360);
        int color = c.getRGB();

        Matrix4f matrix = matrices.peek().getPositionMatrix();
        float a = (float) (color >> 24 & 255) / 255.0F;
        float r = (float) (color >> 16 & 255) / 255.0F;
        float g = (float) (color >> 8 & 255) / 255.0F;
        float b = (float) (color & 255) / 255.0F;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);

        BufferBuilder bufferBuilder = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        for (int i = 0; i < 360; i += Math.min(360 / segments1, 360 - i)) {
            double radians = Math.toRadians(i);
            double sin = Math.sin(radians) * rad;
            double cos = Math.cos(radians) * rad;
            bufferBuilder.vertex(matrix, (float) (originX + sin), (float) (originY + cos), 0).color(r, g, b, a);
        }
        BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());

        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    public static void renderRoundedQuadInternal(Matrix4f matrix, float cr, float cg, float cb, float ca,
                                                 double fromX, double fromY, double toX, double toY,
                                                 double corner1, double corner2, double corner3, double corner4,
                                                 double samples) {
        double width = Math.max(0.0, toX - fromX);
        double height = Math.max(0.0, toY - fromY);
        double maxRadius = Math.min(width, height) * 0.5;
        double r1 = Math.min(Math.max(0.0, corner1), maxRadius);
        double r2 = Math.min(Math.max(0.0, corner2), maxRadius);
        double r3 = Math.min(Math.max(0.0, corner3), maxRadius);
        double r4 = Math.min(Math.max(0.0, corner4), maxRadius);
        int segments = Math.max(4, (int) Math.round(samples));

        BufferBuilder bufferBuilder = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        float cx = (float) ((fromX + toX) * 0.5);
        float cy = (float) ((fromY + toY) * 0.5);
        bufferBuilder.vertex(matrix, cx, cy, 0.0F).color(cr, cg, cb, ca);

        appendArc(bufferBuilder, matrix, toX - r2, fromY + r2, r2, 270.0, 360.0, segments, cr, cg, cb, ca);
        appendArc(bufferBuilder, matrix, toX - r4, toY - r4, r4, 0.0, 90.0, segments, cr, cg, cb, ca);
        appendArc(bufferBuilder, matrix, fromX + r3, toY - r3, r3, 90.0, 180.0, segments, cr, cg, cb, ca);
        appendArc(bufferBuilder, matrix, fromX + r1, fromY + r1, r1, 180.0, 270.0, segments, cr, cg, cb, ca);

        // Close the fan loop cleanly.
        double startRad = Math.toRadians(270.0);
        float sx = (float) (toX - r2 + Math.cos(startRad) * r2);
        float sy = (float) (fromY + r2 + Math.sin(startRad) * r2);
        bufferBuilder.vertex(matrix, sx, sy, 0.0F).color(cr, cg, cb, ca);

        BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());
    }

    private static void appendArc(BufferBuilder bufferBuilder, Matrix4f matrix, double centerX, double centerY, double radius,
                                  double startDeg, double endDeg, int segments,
                                  float cr, float cg, float cb, float ca) {
        if (radius <= 0.0) {
            bufferBuilder.vertex(matrix, (float) centerX, (float) centerY, 0.0F).color(cr, cg, cb, ca);
            return;
        }

        double step = (endDeg - startDeg) / segments;
        for (int i = 0; i <= segments; i++) {
            double deg = startDeg + (step * i);
            double rad = Math.toRadians(deg);
            float x = (float) (centerX + (Math.cos(rad) * radius));
            float y = (float) (centerY + (Math.sin(rad) * radius));
            bufferBuilder.vertex(matrix, x, y, 0.0F).color(cr, cg, cb, ca);
        }
    }

    /**
     * Draw a simple 3D outline box around a LivingEntity.
     * Needed by TargetESP and other visuals.
     */
    public static void drawBox(MatrixStack matrices, LivingEntity entity, int color, float lineWidth) {
        if (entity == null) return;

        Vec3d cam = MinecraftClient.getInstance().gameRenderer.getCamera().getPos();
        var bb = entity.getBoundingBox();

        double minX = bb.minX - cam.x;
        double minY = bb.minY - cam.y;
        double minZ = bb.minZ - cam.z;
        double maxX = bb.maxX - cam.x;
        double maxY = bb.maxY - cam.y;
        double maxZ = bb.maxZ - cam.z;

        Matrix4f m = matrices.peek().getPositionMatrix();

        float a = ((color >> 24) & 0xFF) / 255f;
        float r = ((color >> 16) & 0xFF) / 255f;
        float g = ((color >> 8) & 0xFF) / 255f;
        float b = (color & 0xFF) / 255f;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.lineWidth(lineWidth);
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        GL11.glDepthFunc(GL11.GL_ALWAYS);

        BufferBuilder bbuilder = Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);

        // 12 edges of AABB
        // bottom rectangle
        v(bbuilder, m, minX, minY, minZ, r, g, b, a); v(bbuilder, m, maxX, minY, minZ, r, g, b, a);
        v(bbuilder, m, maxX, minY, minZ, r, g, b, a); v(bbuilder, m, maxX, minY, maxZ, r, g, b, a);
        v(bbuilder, m, maxX, minY, maxZ, r, g, b, a); v(bbuilder, m, minX, minY, maxZ, r, g, b, a);
        v(bbuilder, m, minX, minY, maxZ, r, g, b, a); v(bbuilder, m, minX, minY, minZ, r, g, b, a);

        // top rectangle
        v(bbuilder, m, minX, maxY, minZ, r, g, b, a); v(bbuilder, m, maxX, maxY, minZ, r, g, b, a);
        v(bbuilder, m, maxX, maxY, minZ, r, g, b, a); v(bbuilder, m, maxX, maxY, maxZ, r, g, b, a);
        v(bbuilder, m, maxX, maxY, maxZ, r, g, b, a); v(bbuilder, m, minX, maxY, maxZ, r, g, b, a);
        v(bbuilder, m, minX, maxY, maxZ, r, g, b, a); v(bbuilder, m, minX, maxY, minZ, r, g, b, a);

        // verticals
        v(bbuilder, m, minX, minY, minZ, r, g, b, a); v(bbuilder, m, minX, maxY, minZ, r, g, b, a);
        v(bbuilder, m, maxX, minY, minZ, r, g, b, a); v(bbuilder, m, maxX, maxY, minZ, r, g, b, a);
        v(bbuilder, m, maxX, minY, maxZ, r, g, b, a); v(bbuilder, m, maxX, maxY, maxZ, r, g, b, a);
        v(bbuilder, m, minX, minY, maxZ, r, g, b, a); v(bbuilder, m, minX, maxY, maxZ, r, g, b, a);

        BufferRenderer.drawWithGlobalProgram(bbuilder.end());

        GL11.glDepthFunc(GL11.GL_LEQUAL);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    /**
     * Simple stub for old API. (We no longer render 3D text here.)
     */
    public static void drawText3D(MatrixStack matrices, String text, Vec3d pos, int color) {
        // Intentionally no-op to keep builds working without a billboard text renderer.
    }

    private static void v(BufferBuilder b, Matrix4f m, double x, double y, double z, float r, float g, float bl, float a) {
        b.vertex(m, (float) x, (float) y, (float) z).color(r, g, bl, a);
    }
}
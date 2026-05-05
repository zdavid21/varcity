package hack.skate.client.utils;

import hack.skate.client.mixin.MinecraftClientAccessor;
import hack.skate.client.mixin.MouseHandlerAccessor;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MouseSimulation implements MinecraftAccess {

    public static final HashMap<Integer, Boolean> mouseButtons = new HashMap<>();
    public static final ExecutorService clickExecutor = Executors.newFixedThreadPool(100);

    private MouseSimulation() {}

    public static MouseHandlerAccessor getMouseHandler() {
        return (MouseHandlerAccessor) ((MinecraftClientAccessor) mc).getMouse();
    }

    public static boolean isMouseButtonPressed(int keyCode) {
        Boolean key = mouseButtons.get(keyCode);
        return key != null && key;
    }

    public static void mousePress(int keyCode) {
        mouseButtons.put(keyCode, true);
        getMouseHandler().press(mc.getWindow().getHandle(), keyCode, GLFW.GLFW_PRESS, 0);
    }

    public static void mouseRelease(int keyCode) {
        mouseButtons.put(keyCode, false);
        getMouseHandler().press(mc.getWindow().getHandle(), keyCode, GLFW.GLFW_RELEASE, 0);
    }

    public static void mouseClick(int keyCode, int millis) {
        clickExecutor.submit(() -> {
            try {
                mousePress(keyCode);
                Thread.sleep(millis);
                mouseRelease(keyCode);
            } catch (InterruptedException ignored) {}
        });
    }

    public static void mouseClick(int keyCode) {
        mouseClick(keyCode, 35);
    }
}

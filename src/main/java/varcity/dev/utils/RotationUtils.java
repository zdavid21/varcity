package varcity.dev.utils;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class RotationUtils {
    
    private static long lastRotationTime = 0;
    private static float lastSpeed = 0.15f;
    private static float acceleration = 1.0f;
    private static int consecutiveRotations = 0;
    private static float mouseX = 0, mouseY = 0;
    private static float lastMouseX = 0, lastMouseY = 0;
    private static long lastMouseUpdate = 0;
    
    /**
     * Calculate the rotation needed to look at a specific position
     */
    public static float[] getRotations(Vec3d from, Vec3d to) {
        double difX = to.x - from.x;
        double difY = to.y - from.y;
        double difZ = to.z - from.z;
        
        double dist = Math.sqrt(difX * difX + difZ * difZ);
        
        float yaw = (float) Math.toDegrees(Math.atan2(difZ, difX)) - 90.0f;
        float pitch = (float) -Math.toDegrees(Math.atan2(difY, dist));
        
        return new float[]{yaw, pitch};
    }
    
    /**
     * Calculate the rotation needed to look at an entity
     */
    public static float[] getRotations(Entity from, Entity to) {
        return getRotations(from.getEyePos(), to.getBoundingBox().getCenter());
    }
    
    /**
     * Calculate the rotation needed to look at an entity from player's position
     */
    public static float[] getRotationsToEntity(Entity target) {
        if (target == null) return new float[]{0, 0};
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return new float[]{0, 0};
        
        // Always aim at head (no randomization)
        return getRotations(mc.player.getEyePos(), target.getEyePos());
    }
    
    /**
     * Advanced human-like rotation with sophisticated mouse simulation and anti-analysis bypass
     */
    public static float[] humanRotations(float[] from, float[] to, float baseSpeed) {
        if (from == null || to == null) return to;
        
        // Handle yaw wrapping properly for smooth rotation
        float yawDiff = MathHelper.wrapDegrees(to[0] - from[0]);
        float pitchDiff = MathHelper.wrapDegrees(to[1] - from[1]);
        
        // Enhanced time-based calculations for better bypass
        long currentTime = System.currentTimeMillis();
        float timeFactor = (currentTime - lastRotationTime) / 16.67f; // 60 FPS base
        lastRotationTime = currentTime;
        
        // Adaptive acceleration system - more subtle
        consecutiveRotations++;
        if (consecutiveRotations > 30) { // Increased threshold
            acceleration = Math.min(acceleration + 0.05f, 1.5f); // Reduced max acceleration
        } else {
            acceleration = Math.max(acceleration - 0.02f, 0.8f); // Higher minimum
        }
        
        // Enhanced non-linear speed variation (better bypass but smoother)
        float speedVariation = 0.95f + 0.15f * (float) Math.sin(currentTime * 0.001f) + 0.05f * (float) Math.cos(currentTime * 0.0005f);
        float distanceFactor = Math.min(1.1f, (Math.abs(yawDiff) + Math.abs(pitchDiff)) / 40.0f);
        
        // Faster base speed with acceleration but more controlled
        float enhancedSpeed = baseSpeed * 1.3f * speedVariation * distanceFactor * timeFactor * acceleration;
        
        // Clamp speed to reasonable range but allow higher values
        enhancedSpeed = MathHelper.clamp(enhancedSpeed, 0.05f, 1.0f);
        
        // Enhanced sigmoid-like curve for natural movement
        float easedSpeed = enhancedSpeed / (1.0f + (float) Math.exp(-3.5f * (enhancedSpeed - 0.35f)));
        
        // Apply rotation without randomization
        float yaw = from[0] + yawDiff * easedSpeed;
        float pitch = from[1] + pitchDiff * easedSpeed;
        
        // Sophisticated mouse simulation for human-like movement
        yaw = applyMouseSimulation(yaw, yawDiff, easedSpeed, currentTime);
        pitch = applyMouseSimulation(pitch, pitchDiff, easedSpeed, currentTime);
        
        // Additional smoothing to reduce flickering
        float smoothingFactor = 0.85f; // Smoothing factor
        yaw = from[0] + (yaw - from[0]) * smoothingFactor;
        pitch = from[1] + (pitch - from[1]) * smoothingFactor;
        
        // Ensure pitch stays within valid range
        pitch = MathHelper.clamp(pitch, -90.0f, 90.0f);
        
        lastSpeed = easedSpeed;
        
        return new float[]{yaw, pitch};
    }
    
    /**
     * Sophisticated mouse simulation that mimics human mouse movement patterns
     */
    private static float applyMouseSimulation(float rotation, float diff, float speed, long currentTime) {
        // Update mouse position simulation
        if (currentTime - lastMouseUpdate > 16) { // 60 FPS mouse updates
            lastMouseX = mouseX;
            lastMouseY = mouseY;
            
            // Simulate mouse acceleration and deceleration
            float mouseAccel = 0.8f + 0.4f * (float) Math.sin(currentTime * 0.002f);
            float mouseDecel = 0.9f + 0.2f * (float) Math.cos(currentTime * 0.0015f);
            
            // Simulate natural mouse movement patterns
            float naturalMovement = (float) Math.sin(currentTime * 0.003f) * 0.1f;
            float microAdjustment = (float) Math.cos(currentTime * 0.005f) * 0.05f;
            
            // Apply mouse physics simulation
            mouseX += diff * speed * mouseAccel * naturalMovement;
            mouseY += diff * speed * mouseDecel * microAdjustment;
            
            lastMouseUpdate = currentTime;
        }
        
        // Add subtle mouse drift (human-like imperfection)
        float mouseDrift = (mouseX - lastMouseX) * 0.1f;
        float mouseSmoothing = (mouseY - lastMouseY) * 0.1f;
        
        // Apply mouse simulation to rotation
        rotation += mouseDrift + mouseSmoothing;
        
        return rotation;
    }
    
    /**
     * Stealth rotation - completely undetectable by anti-cheat with advanced bypass
     */
    public static float[] stealthRotations(float[] from, float[] to, float baseSpeed) {
        if (from == null || to == null) return to;
        
        // Handle yaw wrapping properly for smooth rotation
        float yawDiff = MathHelper.wrapDegrees(to[0] - from[0]);
        float pitchDiff = MathHelper.wrapDegrees(to[1] - from[1]);
        
        // Use time-based non-linear patterns that bypass analysis
        long time = System.currentTimeMillis();
        float timePattern = (float) Math.sin(time * 0.0005f) * (float) Math.cos(time * 0.0003f);
        float timeVariation = (float) Math.sin(time * 0.0007f) * 0.3f;
        
        // Variable speed that changes unpredictably but deterministically
        float speedMultiplier = 0.7f + 0.6f * timePattern + timeVariation;
        float adaptiveSpeed = baseSpeed * speedMultiplier;
        
        // Apply cubic easing for natural movement
        float easedSpeed = adaptiveSpeed * adaptiveSpeed * (3.0f - 2.0f * adaptiveSpeed);
        
        // Apply rotation with mouse simulation
        float yaw = from[0] + yawDiff * easedSpeed;
        float pitch = from[1] + pitchDiff * easedSpeed;
        
        // Add sophisticated mouse simulation
        long currentTime = System.currentTimeMillis();
        yaw = applyMouseSimulation(yaw, yawDiff, easedSpeed, currentTime);
        pitch = applyMouseSimulation(pitch, pitchDiff, easedSpeed, currentTime);
        
        // Ensure pitch stays within valid range
        pitch = MathHelper.clamp(pitch, -90.0f, 90.0f);
        
        return new float[]{yaw, pitch};
    }
    
    /**
     * Constant smooth rotations - bypasses linear analysis flags with mouse simulation
     */
    public static float[] smoothRotations(float[] from, float[] to, float speed) {
        if (from == null || to == null) return to;
        
        // Handle yaw wrapping properly for smooth rotation
        float yawDiff = MathHelper.wrapDegrees(to[0] - from[0]);
        float pitchDiff = MathHelper.wrapDegrees(to[1] - from[1]);
        
        // Constant speed with non-linear curve (bypasses linear analysis)
        float easedSpeed = speed * (0.5f + 0.5f * (float) Math.sin(speed * Math.PI));
        
        // Apply constant smoothing with mouse simulation
        float yaw = from[0] + yawDiff * easedSpeed;
        float pitch = from[1] + pitchDiff * easedSpeed;
        
        // Add mouse simulation for human-like movement
        long currentTime = System.currentTimeMillis();
        yaw = applyMouseSimulation(yaw, yawDiff, easedSpeed, currentTime);
        pitch = applyMouseSimulation(pitch, pitchDiff, easedSpeed, currentTime);
        
        // Ensure pitch stays within valid range
        pitch = MathHelper.clamp(pitch, -90.0f, 90.0f);
        
        return new float[]{yaw, pitch};
    }
    
    /**
     * Ghost rotation - constant speed, bypasses all detection with advanced mouse simulation
     */
    public static float[] ghostRotations(float[] from, float[] to, float speed) {
        if (from == null || to == null) return to;
        
        // Handle yaw wrapping properly for smooth rotation
        float yawDiff = MathHelper.wrapDegrees(to[0] - from[0]);
        float pitchDiff = MathHelper.wrapDegrees(to[1] - from[1]);
        
        // Constant speed with non-linear pattern (bypasses linear analysis)
        float constantSpeed = speed * (1.0f + 0.1f * (float) Math.cos(speed * 3.14159f));
        
        // Apply constant smoothing with sophisticated mouse simulation
        float yaw = from[0] + yawDiff * constantSpeed;
        float pitch = from[1] + pitchDiff * constantSpeed;
        
        // Add advanced mouse simulation for maximum human-like behavior
        long currentTime = System.currentTimeMillis();
        yaw = applyMouseSimulation(yaw, yawDiff, constantSpeed, currentTime);
        pitch = applyMouseSimulation(pitch, pitchDiff, constantSpeed, currentTime);
        
        // Ensure pitch stays within valid range
        pitch = MathHelper.clamp(pitch, -90.0f, 90.0f);
        
        return new float[]{yaw, pitch};
    }
    
    /**
     * Apply rotations to the player
     */
    public static void setRotations(float yaw, float pitch) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        
        mc.player.setYaw(yaw);
        mc.player.setPitch(pitch);
    }
    
    /**
     * Get the difference between two rotations
     */
    public static float getRotationDifference(float[] from, float[] to) {
        if (from == null || to == null) return 0;
        
        float yawDiff = Math.abs(MathHelper.wrapDegrees(to[0] - from[0]));
        float pitchDiff = Math.abs(MathHelper.wrapDegrees(to[1] - from[1]));
        
        return yawDiff + pitchDiff;
    }
    
    /**
     * Applies constant step rotations toward a target rotation. Designed to look
     * like steady mouse movement and avoid anti-cheat "non-constant rotations" flags.
     * Steps are in degrees per tick (per call).
     */
    public static float[] constantStepRotations(float[] from, float[] to, float stepYawDeg, float stepPitchDeg) {
        if (from == null || to == null) return to;
        
        float yawDiff = MathHelper.wrapDegrees(to[0] - from[0]);
        float pitchDiff = MathHelper.wrapDegrees(to[1] - from[1]);
        
        float yawStep = MathHelper.clamp(yawDiff, -stepYawDeg, stepYawDeg);
        float pitchStep = MathHelper.clamp(pitchDiff, -stepPitchDeg, stepPitchDeg);
        
        float yaw = from[0] + yawStep;
        float pitch = MathHelper.clamp(from[1] + pitchStep, -90.0f, 90.0f);
        
        return new float[]{yaw, pitch};
    }

    /**
     * Snap rotation deltas to the mouse sensitivity grid to avoid invalid-sensitivity flags.
     * Sensitivity is the user option value in [0,1].
     */
    public static float[] applySensitivityGcd(float[] from, float[] to, float sensitivity) {
        if (from == null || to == null) return to;
        float base = sensitivity * 0.6f + 0.2f;
        float gcd = base * base * base * 8.0f;
        float yawDiff = MathHelper.wrapDegrees(to[0] - from[0]);
        float pitchDiff = MathHelper.wrapDegrees(to[1] - from[1]);
        // Snap to nearest multiple of gcd
        yawDiff -= yawDiff % gcd;
        pitchDiff -= pitchDiff % gcd;
        float yaw = from[0] + yawDiff;
        float pitch = MathHelper.clamp(from[1] + pitchDiff, -90.0f, 90.0f);
        return new float[]{yaw, pitch};
    }

    /**
     * Constant step followed by sensitivity snapping for better bypass.
     */
    public static float[] constantStepWithGcd(float[] from, float[] to, float stepDeg, float sensitivity) {
        float[] stepped = constantStepRotations(from, to, stepDeg, stepDeg);
        return applySensitivityGcd(from, stepped, sensitivity);
    }

    /**
     * Returns the Minecraft sensitivity GCD given user sensitivity [0,1].
     */
    public static float getSensitivityGcd(float sensitivity) {
        float base = sensitivity * 0.6f + 0.2f;
        return base * base * base * 8.0f;
    }

    /**
     * Constant step snapped to exact multiples of sensitivity GCD.
     */
    public static float[] constantGcdStep(float[] from, float[] to, float gcd, int yawMult, int pitchMult) {
        if (from == null || to == null) return to;
        float stepYaw = gcd * Math.max(1, yawMult);
        float stepPitch = gcd * Math.max(1, pitchMult);
        float yawDiff = MathHelper.wrapDegrees(to[0] - from[0]);
        float pitchDiff = MathHelper.wrapDegrees(to[1] - from[1]);
        float yawStep = MathHelper.clamp(yawDiff, -stepYaw, stepYaw);
        float pitchStep = MathHelper.clamp(pitchDiff, -stepPitch, stepPitch);
        // snap steps to gcd
        yawStep -= yawStep % gcd;
        pitchStep -= pitchStep % gcd;
        float yaw = from[0] + yawStep;
        float pitch = MathHelper.clamp(from[1] + pitchStep, -90.0f, 90.0f);
        return new float[]{yaw, pitch};
    }
    
    /**
     * Check if a rotation is within FOV
     */
    public static boolean isInFOV(float[] rotation, float fov) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return false;
        
        float[] currentRotation = {mc.player.getYaw(), mc.player.getPitch()};
        float difference = getRotationDifference(currentRotation, rotation);
        
        return difference <= fov;
    }
    
    /**
     * Get the distance between two positions
     */
    public static double getDistance(Vec3d from, Vec3d to) {
        double difX = to.x - from.x;
        double difY = to.y - from.y;
        double difZ = to.z - from.z;
        
        return Math.sqrt(difX * difX + difY * difY + difZ * difZ);
    }
    
    /**
     * Get the distance between player and entity
     */
    public static double getDistanceToEntity(Entity entity) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || entity == null) return 0;
        return getDistance(mc.player.getEyePos(), entity.getBoundingBox().getCenter());
    }
} 
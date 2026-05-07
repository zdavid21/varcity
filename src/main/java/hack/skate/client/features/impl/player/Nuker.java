package hack.skate.client.features.impl.player;

import hack.skate.client.event.Subscribe;
import hack.skate.client.event.impl.EventRender3D;
import hack.skate.client.event.impl.EventTick;
import hack.skate.client.features.Category;
import hack.skate.client.features.Feature;
import hack.skate.client.features.settings.impl.BoolSetting;
import hack.skate.client.features.settings.impl.FloatSetting;
import hack.skate.client.features.settings.impl.IntSetting;
import hack.skate.client.features.settings.impl.ModeSetting;
import hack.skate.client.utils.MouseSimulation;
import hack.skate.client.utils.rotation.RotationSnapUtil;
import hack.skate.client.config.ColorConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.block.Block;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;
import net.minecraft.block.BlockState;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.registry.tag.BlockTags;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Comparator;

public final class Nuker extends Feature {

    private final FloatSetting delayMs     = new FloatSetting("Delay (ms)",    0.0f, 0.0f,  1000.0f, 1.0f);
    private final FloatSetting breakRange  = new FloatSetting("Break Range",   4.0f, 1.0f,   10.0f, 0.5f);
    private final FloatSetting searchRange = new FloatSetting("Search Range", 10.0f, 1.0f,   256.0f, 1.0f);
    private final FloatSetting rotationSpeed = new FloatSetting("Rotation Speed", 180.0f, 30.0f, 360.0f, 10.0f);
    private final IntSetting   multiBlock  = new IntSetting("Multi-Block", 1, 1, 50);
    private final BoolSetting  swing       = new BoolSetting("Swing",         true);
    private final BoolSetting  rotate      = new BoolSetting("Rotate",        true);
    private final BoolSetting  silentRotate = new BoolSetting("Silent Rotate", true);
    private final BoolSetting  instantRotate = new BoolSetting("Instant Rotate", false);
    private final BoolSetting  holdClick   = new BoolSetting("Hold Click",    true);
    private final ModeSetting  target      = new ModeSetting("Target", "Same As First",
            "Same As First", "Logs Only", "All Blocks");
    
    // Public getter for RenderTargets
    public ArrayList<BlockPos> getBreakingPositions() {
        return breakingPositions;
    }

    private BlockPos cur;
    private BlockPos firstPos;
    private Block    firstBlock;
    private ArrayList<BlockPos> breakingPositions;
    private ArrayList<BlockPos> startedBlocks; // Track which blocks we've called attackBlock on
    private long     lastDefaultBreakAt;
    private long     lastStartAt;
    private boolean  forcingAttack;
    private int      blockBreakingCooldown;
    private float    lastBlockBreakProgress;
    private float    serverYaw;
    private float    serverPitch;
    private int      rotationPacketCooldown;

    public Nuker() {
        super("Nuker", "Breaks blocks around you.", -1, Category.PLAYER);
    }

    @Override
    public void onEnable() {
        this.cur                = null;
        this.firstPos           = null;
        this.firstBlock         = null;
        this.breakingPositions  = new ArrayList<>();
        this.startedBlocks      = new ArrayList<>();
        this.lastDefaultBreakAt = 0L;
        this.lastStartAt        = 0L;
        this.forcingAttack      = false;
        this.blockBreakingCooldown = 0;
        this.lastBlockBreakProgress = 0.0f;
        this.rotationPacketCooldown = 0;
        if (mc.player != null) {
            this.serverYaw = mc.player.getYaw();
            this.serverPitch = mc.player.getPitch();
        }
        super.onEnable();
    }

    @Override
    public void onDisable() {
        releaseAttack();
        super.onDisable();
    }

    @Subscribe
    public void onTick(EventTick event) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) {
            return;
        }
        if (mc.currentScreen != null) {
            releaseAttack();
            return;
        }
        
        // Decrement cooldowns
        if (this.blockBreakingCooldown > 0) {
            this.blockBreakingCooldown--;
        }
        if (this.rotationPacketCooldown > 0) {
            this.rotationPacketCooldown--;
        }
        
        this.captureFirstBlock();
        this.runNuker();
    }

    private void captureFirstBlock() {
        if (this.firstBlock != null || !this.target.is("Same As First")) {
            return;
        }
        HitResult hit = mc.crosshairTarget;
        if (!(hit instanceof BlockHitResult bhr)) {
            return;
        }
        BlockPos pos = bhr.getBlockPos();
        BlockState state = mc.world.getBlockState(pos);
        if (state.isAir() || state.getHardness(mc.world, pos) < 0.0f) {
            return;
        }
        this.firstPos   = pos;
        this.firstBlock = state.getBlock();
    }

    private void runNuker() {
        if (this.target.is("Same As First") && this.firstBlock == null) {
            return;
        }
        long now   = System.currentTimeMillis();
        long delay = Math.max(0L, Math.round(this.delayMs.getValue()));
        
        // Clean up broken blocks from the list
        breakingPositions.removeIf(pos -> {
            BlockState state = mc.world.getBlockState(pos);
            boolean shouldRemove = state.isAir() || !this.valid(pos) || !this.withinBreakRange(pos);
            if (shouldRemove) {
                startedBlocks.remove(pos); // Also remove from started blocks
            }
            return shouldRemove;
        });
        
        int maxBlocks = multiBlock.getValue();
        
        // Process existing blocks being broken
        if (!breakingPositions.isEmpty()) {
            // Break multiple blocks at once if multi-block > 1
            int blocksToProcess = Math.min(maxBlocks, breakingPositions.size());
            
            for (int i = 0; i < blocksToProcess; i++) {
                BlockPos currentBlock = breakingPositions.get(i);
                
                if (this.rotate.getValue()) {
                    this.rotateTo(currentBlock);
                }
                holdAttack();
                
                // Only update breaking progress if cooldown is 0
                if (this.blockBreakingCooldown == 0) {
                    this.breakBlock(currentBlock);
                    if (this.swing.getValue()) {
                        mc.player.swingHand(Hand.MAIN_HAND);
                    }
                }
            }
            return;
        }
        
        if (now - this.lastStartAt < delay) {
            return;
        }
        
        // Find multiple blocks to break
        ArrayList<BlockPos> newBlocks = this.findMultiple(maxBlocks);
        
        if (newBlocks.isEmpty()) {
            releaseAttack();
            return;
        }
        
        this.forcingAttack = false;
        this.breakingPositions = newBlocks;
        this.lastStartAt = now;
        this.blockBreakingCooldown = 0;
        this.lastBlockBreakProgress = 0.0f;
        
        // Start breaking all found blocks
        for (BlockPos pos : breakingPositions) {
            if (this.rotate.getValue()) {
                this.rotateTo(pos);
            }
            holdAttack();
            this.breakBlock(pos);
            if (this.swing.getValue()) {
                mc.player.swingHand(Hand.MAIN_HAND);
            }
        }
    }

    private void breakBlock(BlockPos p) {
        Direction side = this.getHitSide(p);
        
        // Check if this is a new block we're starting to break
        boolean isNewBlock = !startedBlocks.contains(p);
        
        if (isNewBlock) {
            // Start breaking - use attackBlock like manual breaking
            mc.interactionManager.attackBlock(p, side);
            startedBlocks.add(p);
            this.blockBreakingCooldown = 5; // Standard delay after starting
        } else {
            // Continue breaking - use updateBlockBreakingProgress
            mc.interactionManager.updateBlockBreakingProgress(p, side);
            this.blockBreakingCooldown = 5; // Standard delay between updates
        }
    }

    private Direction getHitSide(BlockPos p) {
        Vec3d eye    = mc.player.getEyePos();
        Vec3d center = Vec3d.ofCenter(p);
        Vec3d diff   = center.subtract(eye);
        return Direction.getFacing(diff.x, diff.y, diff.z).getOpposite();
    }

    private void rotateTo(BlockPos pos) {
        Vec3d eye    = mc.player.getEyePos();
        Vec3d center = Vec3d.ofCenter(pos);
        Vec3d vec    = center.subtract(eye).normalize();
        float targetYaw   = (float) Math.toDegrees(Math.atan2(-vec.x, vec.z));
        float targetPitch = (float) Math.toDegrees(Math.asin(-vec.y));
        float currentYaw   = silentRotate.getValue() ? this.serverYaw : mc.player.getYaw();
        float currentPitch = silentRotate.getValue() ? this.serverPitch : mc.player.getPitch();
        
        float newYaw;
        float newPitch;
        
        if (instantRotate.getValue()) {
            // Instant rotation - snap directly to target
            newYaw = targetYaw;
            newPitch = MathHelper.clamp(targetPitch, -90.0f, 90.0f);
        } else {
            // Smooth rotation with configurable speed
            float maxRotationPerTick = rotationSpeed.getValue() / 20.0f; // Convert to per-tick
            
            // Calculate yaw difference
            float yawDiff = targetYaw - currentYaw;
            while (yawDiff > 180.0f) yawDiff -= 360.0f;
            while (yawDiff < -180.0f) yawDiff += 360.0f;
            
            // Calculate pitch difference
            float pitchDiff = targetPitch - currentPitch;
            
            // Clamp rotation speed
            float yawStep = MathHelper.clamp(yawDiff, -maxRotationPerTick, maxRotationPerTick);
            float pitchStep = MathHelper.clamp(pitchDiff, -maxRotationPerTick, maxRotationPerTick);
            
            // Apply rotation
            newYaw = currentYaw + yawStep;
            newPitch = MathHelper.clamp(currentPitch + pitchStep, -90.0f, 90.0f);
        }
        
        // Apply GCD
        newYaw = (float) RotationSnapUtil.applyGCD(newYaw, currentYaw);
        newPitch = (float) RotationSnapUtil.applyGCD(newPitch, currentPitch);
        
        if (silentRotate.getValue()) {
            // Silent rotation - only send to server, don't change client view
            this.serverYaw = newYaw;
            this.serverPitch = newPitch;
            // Only send packet if cooldown is 0 to avoid spam
            if (this.rotationPacketCooldown == 0) {
                sendRotationPacket(newYaw, newPitch);
                this.rotationPacketCooldown = 5; // Wait 5 ticks between rotation packets (250ms)
            }
        } else {
            // Normal rotation - change client view
            mc.player.setYaw(newYaw);
            mc.player.setPitch(newPitch);
        }
    }
    
    private void sendRotationPacket(float yaw, float pitch) {
        if (mc.player == null || mc.getNetworkHandler() == null) return;
        
        mc.getNetworkHandler().sendPacket(
            new PlayerMoveC2SPacket.LookAndOnGround(
                yaw, 
                pitch, 
                mc.player.isOnGround(),
                mc.player.horizontalCollision
            )
        );
    }

    private BlockPos find() {
        int r = (int) Math.round(this.searchRange.getValue());
        BlockPos origin = this.firstPos != null ? this.firstPos : mc.player.getBlockPos();
        ArrayList<BlockPos> list = new ArrayList<>();
        
        // Prioritize blocks within break range first for faster switching
        double breakRangeSq = this.breakRange.getValue() * this.breakRange.getValue();
        
        for (int x = -r; x <= r; ++x) {
            for (int y = -r; y <= r; ++y) {
                for (int z = -r; z <= r; ++z) {
                    BlockPos p = origin.add(x, y, z);
                    if (!this.valid(p)) continue;
                    
                    double distSq = mc.player.squaredDistanceTo(Vec3d.ofCenter(p));
                    // Only add blocks within break range
                    if (distSq <= breakRangeSq) {
                        list.add(p);
                    }
                }
            }
        }
        
        // Return closest block for instant switching
        return list.stream()
                .min(Comparator.comparingDouble(
                        p -> mc.player.squaredDistanceTo(Vec3d.ofCenter(p))))
                .orElse(null);
    }
    
    private ArrayList<BlockPos> findMultiple(int maxBlocks) {
        int r = (int) Math.round(this.searchRange.getValue());
        BlockPos origin = this.firstPos != null ? this.firstPos : mc.player.getBlockPos();
        ArrayList<BlockPos> list = new ArrayList<>();
        
        // Prioritize blocks within break range first for faster switching
        double breakRangeSq = this.breakRange.getValue() * this.breakRange.getValue();
        
        for (int x = -r; x <= r; ++x) {
            for (int y = -r; y <= r; ++y) {
                for (int z = -r; z <= r; ++z) {
                    BlockPos p = origin.add(x, y, z);
                    if (!this.valid(p)) continue;
                    
                    double distSq = mc.player.squaredDistanceTo(Vec3d.ofCenter(p));
                    // Only add blocks within break range
                    if (distSq <= breakRangeSq) {
                        list.add(p);
                    }
                }
            }
        }
        
        // Sort by distance and return the closest N blocks
        return list.stream()
                .sorted(Comparator.comparingDouble(
                        p -> mc.player.squaredDistanceTo(Vec3d.ofCenter(p))))
                .limit(maxBlocks)
                .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);
    }

    private boolean withinBreakRange(BlockPos p) {
        double r     = Math.max(0.0, this.breakRange.getValue());
        double maxSq = r * r;
        return mc.player.squaredDistanceTo(Vec3d.ofCenter(p)) <= maxSq;
    }

    private boolean valid(BlockPos p) {
        BlockState state = mc.world.getBlockState(p);
        if (state.isAir() || state.getHardness(mc.world, p) < 0.0f) {
            return false;
        }
        if (this.target.is("All Blocks")) {
            return true;
        }
        if (this.target.is("Same As First")) {
            return this.firstBlock != null && state.getBlock() == this.firstBlock;
        }
        String key = state.getBlock().getTranslationKey().toLowerCase();
        return key.contains("log") || key.contains("wood") || key.contains("stem")
                || state.isIn(BlockTags.LOGS);
    }

    private void holdAttack() {
        if (!this.holdClick.getValue() || this.forcingAttack) return;
        MouseSimulation.mousePress(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        this.forcingAttack = true;
    }

    private void releaseAttack() {
        if (!this.forcingAttack) return;
        this.forcingAttack = false;
        // Only release the simulated press if the user isn't physically holding left click.
        if (GLFW.glfwGetMouseButton(mc.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) != GLFW.GLFW_PRESS) {
            MouseSimulation.mouseRelease(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        }
    }

}


package hack.skate.client.features.impl.player;

import hack.skate.client.event.Subscribe;
import hack.skate.client.event.impl.EventTick;
import hack.skate.client.features.Category;
import hack.skate.client.features.Feature;
import hack.skate.client.features.settings.impl.BoolSetting;
import hack.skate.client.features.settings.impl.FloatSetting;
import hack.skate.client.features.settings.impl.ModeSetting;
import hack.skate.client.utils.MouseSimulation;
import hack.skate.client.utils.rotation.RotationSnapUtil;
import net.minecraft.block.Block;
import org.lwjgl.glfw.GLFW;import net.minecraft.block.BlockState;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.registry.tag.BlockTags;

import java.util.ArrayList;
import java.util.Comparator;

public final class Nuker extends Feature {

    private final FloatSetting delayMs     = new FloatSetting("Delay (ms)",    0.0f, 0.0f,  1000.0f, 1.0f);
    private final FloatSetting breakRange  = new FloatSetting("Break Range",   4.0f, 1.0f,   10.0f, 0.5f);
    private final FloatSetting searchRange = new FloatSetting("Search Range", 10.0f, 1.0f,   256.0f, 1.0f);
    private final BoolSetting  swing       = new BoolSetting("Swing",         true);
    private final BoolSetting  rotate      = new BoolSetting("Rotate",        true);
    private final BoolSetting  holdClick   = new BoolSetting("Hold Click",    true);
    private final ModeSetting  target      = new ModeSetting("Target", "Same As First",
            "Same As First", "Logs Only", "All Blocks");

    private BlockPos cur;
    private BlockPos firstPos;
    private Block    firstBlock;
    private BlockPos breakingPos;
    private long     lastDefaultBreakAt;
    private long     lastStartAt;
    private boolean  forcingAttack;

    public Nuker() {
        super("Nuker", "Breaks blocks around you.", -1, Category.PLAYER);
    }

    @Override
    public void onEnable() {
        this.cur                = null;
        this.firstPos           = null;
        this.firstBlock         = null;
        this.breakingPos        = null;
        this.lastDefaultBreakAt = 0L;
        this.lastStartAt        = 0L;
        this.forcingAttack      = false;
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
        if (this.breakingPos != null) {
            if (!this.valid(this.breakingPos) || !this.withinBreakRange(this.breakingPos)) {
                this.breakingPos = null;
                this.lastStartAt = now - delay;
            } else {
                if (this.rotate.getValue()) {
                    this.rotateTo(this.breakingPos);
                }
                holdAttack();
                this.breakBlock(this.breakingPos);
                if (this.swing.getValue()) {
                    mc.player.swingHand(Hand.MAIN_HAND);
                }
                return;
            }
        }
        if (now - this.lastStartAt < delay) {
            return;
        }
        this.cur = this.find();
        if (this.cur == null) {
            releaseAttack();
            return;
        }
        this.forcingAttack = false; // reset so holdAttack re-presses for new block
        this.breakingPos = this.cur;
        this.lastStartAt = now;
        if (this.rotate.getValue()) {
            this.rotateTo(this.breakingPos);
        }
        holdAttack();
        this.breakBlock(this.breakingPos);
        if (this.swing.getValue()) {
            mc.player.swingHand(Hand.MAIN_HAND);
        }
    }

    private void breakBlock(BlockPos p) {
        Direction side = this.getHitSide(p);
        if (this.breakingPos == null || !this.breakingPos.equals(p)) {
            mc.interactionManager.attackBlock(p, side);
            this.breakingPos = p;
        } else {
            mc.interactionManager.updateBlockBreakingProgress(p, side);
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
        float yaw          = (float) Math.toDegrees(Math.atan2(-vec.x, vec.z));
        float pitch        = (float) Math.toDegrees(Math.asin(-vec.y));
        float currentYaw   = mc.player.getYaw();
        float currentPitch = mc.player.getPitch();
        mc.player.setYaw(RotationSnapUtil.applyGCD(yaw, currentYaw));
        mc.player.setPitch(MathHelper.clamp(
                (float) RotationSnapUtil.applyGCD(pitch, currentPitch), -90.0f, 90.0f));
    }

    private BlockPos find() {
        int r = (int) Math.round(this.searchRange.getValue());
        BlockPos origin = this.firstPos != null ? this.firstPos : mc.player.getBlockPos();
        ArrayList<BlockPos> list = new ArrayList<>();
        for (int x = -r; x <= r; ++x) {
            for (int y = -r; y <= r; ++y) {
                for (int z = -r; z <= r; ++z) {
                    BlockPos p = origin.add(x, y, z);
                    if (!this.valid(p) || !this.withinBreakRange(p)) continue;
                    list.add(p);
                }
            }
        }
        return list.stream()
                .min(Comparator.comparingDouble(
                        p -> mc.player.squaredDistanceTo(Vec3d.ofCenter(p))))
                .orElse(null);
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


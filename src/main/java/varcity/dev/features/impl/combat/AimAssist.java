package varcity.dev.features.impl.combat;

import varcity.dev.Varcity;
import varcity.dev.event.Subscribe;
import varcity.dev.event.impl.HudEvent;
import varcity.dev.features.Category;
import varcity.dev.features.Feature;
import varcity.dev.features.FeatureInfo;
import varcity.dev.features.settings.impl.BoolSetting;
import varcity.dev.features.settings.impl.FloatSetting;
import varcity.dev.utils.TimerUtils;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.SwordItem;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

@FeatureInfo(name = "AimAssist", description = "Automatically aims at players for you", category = Category.COMBAT)
public final class AimAssist extends Feature {
    private final BoolSetting onlyWeapon = new BoolSetting("Only Weapon", true);
    private final BoolSetting player = new BoolSetting("Players", true);
    private final BoolSetting golyPlayer = new BoolSetting("Naked", true);
    private final BoolSetting mobs = new BoolSetting("Mobs", false);
    private final BoolSetting friend = new BoolSetting("Friends", false);
    private final FloatSetting speed = new FloatSetting("Speed", 0.85f, 0.1f, 1.0f, 0.05f);
    private final FloatSetting distance = new FloatSetting("Distance", 3.2f, 1.5f, 40.0f, 0.1f);

    private final TimerUtils timer = new TimerUtils();
    private LivingEntity target;

    public AimAssist() {
        addSettings(
                onlyWeapon,
                player,
                golyPlayer,
                mobs,
                friend,
                speed,
                distance
        );
    }

    @Override
    public void onEnable() {
        timer.reset();
        super.onEnable();
    }

    @Override
    public void onDisable() {
        target = null;
        super.onDisable();
    }

    @Subscribe
    public void onRenderHud(HudEvent event) {
        if (mc.player == null || mc.currentScreen != null)
            return;

        if (onlyWeapon.getValue() && !(mc.player.getMainHandStack().getItem() instanceof SwordItem || mc.player.getMainHandStack().getItem() instanceof AxeItem))
            return;

        if (target == null || !isValidTarget(target)) {
            updateTarget();
        }

        if (target == null)
            return;

        float spd = speed.getValue();
        
        // Fast aggressive tracking - minimal smoothing, maximum speed
        double distanceToTarget = mc.player.distanceTo(target);
        
        // Calculate target point with slight prediction for movement
        Vec3d targetPos = target.getPos().add(0, target.getHeight() * 0.9f, 0);
        Vec3d targetVelocity = target.getVelocity().multiply(2.0); // 2 tick prediction
        Vec3d predictedPos = targetPos.add(targetVelocity);
        
        Vec3d vec = predictedPos.subtract(mc.player.getEyePos()).normalize();

        float targetYaw = (float) Math.toDegrees(Math.atan2(-vec.x, vec.z));
        float targetPitch = (float) Math.toDegrees(Math.atan2(-vec.y, Math.sqrt(vec.x * vec.x + vec.z * vec.z)));
        float currentYaw = mc.player.getYaw();
        float currentPitch = mc.player.getPitch();
        
        // Calculate raw deltas
        float rawYawDelta = MathHelper.wrapDegrees(targetYaw - currentYaw);
        float rawPitchDelta = targetPitch - currentPitch;
        
        // High speed with minimal micro-smoothing for stability
        float speedMultiplier = spd * 0.95f; // Scale to near-instant
        
        // Minimal threshold for micro-corrections (prevents jitter)
        float minDelta = 0.5f;
        if (Math.abs(rawYawDelta) < minDelta) rawYawDelta = 0;
        if (Math.abs(rawPitchDelta) < minDelta) rawPitchDelta = 0;
        
        // Apply speed with distance scaling (faster when closer)
        float distanceFactor = (float) MathHelper.clamp(2.5 / (distanceToTarget + 0.5), 0.5, 1.2);
        float finalSpeed = speedMultiplier * distanceFactor;
        
        // Clamp delta to prevent overshooting
        float maxDelta = 25.0f * finalSpeed;
        rawYawDelta = MathHelper.clamp(rawYawDelta, -maxDelta, maxDelta);
        rawPitchDelta = MathHelper.clamp(rawPitchDelta, -maxDelta, maxDelta);
        
        float newYaw = currentYaw + rawYawDelta * finalSpeed;
        float newPitch = MathHelper.clamp(currentPitch + rawPitchDelta * finalSpeed, -90f, 90f);
        
        // Apply with minimal GCD compliance
        mc.player.setYaw(applyFastStep(newYaw, currentYaw));
        mc.player.setPitch(MathHelper.clamp(applyFastStep(newPitch, currentPitch), -90f, 90f));
    }

    private float applyFastStep(float target, float current) {
        // Fast direct tracking with minimal interpolation
        float delta = target - current;
        // 95% direct movement for fast tracking
        return current + delta * 0.95f;
    }

    private void updateTarget() {
        LivingEntity bestTarget = null;
        double bestAngle = Double.MAX_VALUE;
        Vec3d eyePos = mc.player.getEyePos();
        Vec3d lookVec = mc.player.getRotationVec(1.0F).normalize();

        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof LivingEntity living))
                continue;
            if (!isValidTarget(living))
                continue;

            Vec3d targetPos = living.getPos().add(0, living.getHeight() * 0.9, 0);
            Vec3d toTarget = targetPos.subtract(eyePos).normalize();
            double dot = MathHelper.clamp(lookVec.dotProduct(toTarget), -1.0, 1.0);
            double angle = Math.acos(dot);

            if (angle < bestAngle) {
                bestAngle = angle;
                bestTarget = living;
            }
        }

        target = bestTarget;
    }

    private boolean isValidTarget(LivingEntity entity) {
        if (entity == mc.player)
            return false;
        if (mc.player.distanceTo(entity) > distance.getValue())
            return false;
        if (!mc.player.canSee(entity))
            return false;

        if (entity instanceof PlayerEntity p) {
            if (!player.getValue())
                return false;
            if (!friend.getValue() && Varcity.friendManager.isFriend(p))
                return false;
            if (!golyPlayer.getValue() && p.getArmorVisibility() <= 0)
                return false;
            if (p.isCreative())
                return false;
        } else if ((entity instanceof Monster || entity instanceof SlimeEntity || entity instanceof VillagerEntity || entity instanceof AnimalEntity) && !mobs.getValue()) {
            return false;
        }

        if (entity instanceof ArmorStandEntity)
            return false;
        return !entity.isInvulnerable() && entity.isAlive();
    }

    public LivingEntity getTarget() {
        return target;
    }
}
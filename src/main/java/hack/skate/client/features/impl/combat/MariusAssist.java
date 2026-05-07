package hack.skate.client.features.impl.combat;

import hack.skate.client.event.Subscribe;
import hack.skate.client.event.impl.EventRender3D;
import hack.skate.client.event.impl.EventTick;
import hack.skate.client.features.Category;
import hack.skate.client.features.Feature;
import hack.skate.client.features.impl.client.FriendManager;
import hack.skate.client.features.settings.impl.BoolSetting;
import hack.skate.client.features.settings.impl.FloatSetting;
import hack.skate.client.utils.EncryptedString;
import hack.skate.client.utils.rotation.RotationSnapUtil;
import hack.skate.client.config.ColorConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.awt.Color;

public final class MariusAssist extends Feature {

    private final FloatSetting range  = new FloatSetting(EncryptedString.of("Range").toString(),  3.2f,  1.0f, 40.0f, 0.1f);
    private final BoolSetting  players = new BoolSetting(EncryptedString.of("Players").toString(), true);
    private final BoolSetting  aimAtClosestPlayer = new BoolSetting(EncryptedString.of("Aim At Closest Player").toString(), false,
            o -> players.getValue());
    private final BoolSetting  nakedPlayers = new BoolSetting(EncryptedString.of("Naked").toString(),   true);
    private final BoolSetting  mobs         = new BoolSetting(EncryptedString.of("Mobs").toString(),    false);
    private final BoolSetting  friends      = new BoolSetting(EncryptedString.of("Friends").toString(), false);
    private final FloatSetting speed        = new FloatSetting(EncryptedString.of("Speed").toString(),  10.0f, 1.0f, 15.0f, 0.5f);
    private final FloatSetting fov          = new FloatSetting(EncryptedString.of("FOV").toString(),    90.0f, 10.0f, 360.0f, 1.0f);
    private final BoolSetting  pauseEating  = new BoolSetting(EncryptedString.of("Pause Eating").toString(), true);

    private long lastAimUpdateTime = 0L;

    private static LivingEntity target;
    
    // Public getter for RenderTargets
    public static LivingEntity getTarget() {
        return target;
    }

    public MariusAssist() {
        super(EncryptedString.of("\uD835\uDC00\uD835\uDC22\uD835\uDC26\uD835\uDC00\uD835\uDC2C\uD835\uDC2C\uD835\uDC22\uD835\uDC2C\uD835\uDC2D").toString(), EncryptedString.of("Smooth aim assist.").toString(), -1, Category.COMBAT);
    }

    @Subscribe
    public void onTick(EventTick event) {
        if (mc.player == null || mc.world == null) {
            return;
        }
        if (pauseEating.getValue() && mc.player.isUsingItem()) {
            return;
        }
        if (target == null || !isValidTarget(target)) {
            updateTarget();
        }
        if (target == null) {
            return;
        }
        aimAtTarget(mc.player, target);
    }

    private void aimAtTarget(PlayerEntity player, LivingEntity target) {
        long now = System.currentTimeMillis();
        if (lastAimUpdateTime == 0L) {
            lastAimUpdateTime = now;
            return;
        }
        float dt = (float)(now - lastAimUpdateTime) / 1000.0f;
        lastAimUpdateTime = now;
        if (dt < 0.001f || dt > 0.1f) return;

        // Pick aim point based on body (chest area)
        Vec3d aimPos = target.getPos().add(0.0, target.getHeight() * 0.75, 0.0);
        Vec3d delta  = aimPos.subtract(player.getEyePos());
        double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);

        float targetYaw   = (float) Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90.0f;
        float targetPitch = (float)(-Math.toDegrees(Math.atan2(delta.y, horizontal)));

        targetYaw   = MathHelper.wrapDegrees(targetYaw);
        targetPitch = MathHelper.clamp(targetPitch, -89.0f, 89.0f);

        // FOV gate — don't aim if target is outside FOV cone
        float yawDiff   = Math.abs(MathHelper.wrapDegrees(targetYaw   - player.getYaw()));
        float pitchDiff = Math.abs(targetPitch - player.getPitch());
        double angleDist = Math.sqrt(yawDiff * yawDiff + pitchDiff * pitchDiff);
        if (angleDist > fov.getValue() / 2.0) return;

        float speedFactor = dt * (speed.getValue() / 10.0f);

        float newYaw   = easeAngle(player.getYaw(),   targetYaw,   speedFactor);
        float newPitch = easeAngle(player.getPitch(), targetPitch, speedFactor);

        player.setYaw(RotationSnapUtil.applyGCD(newYaw, player.getYaw()));
        player.setPitch(MathHelper.clamp(
                (float) RotationSnapUtil.applyGCD(newPitch, player.getPitch()), -89.0f, 89.0f));
    }

    /** Ease-out cubic with slight overshoot — matches the reference smoothing curve. */
    private float easeAngle(float current, float target, float t) {
        float overshoot = 1.70158f;
        float coeff = overshoot + 1.0f;
        t = MathHelper.clamp(t, 0.0f, 1.0f);
        float cubic = 1.0f - (float) Math.pow(1.0f - t, 3.0);
        return current + MathHelper.wrapDegrees(target - current)
                * (1.0f + coeff * (float) Math.pow(cubic - 1.0f, 3.0)
                + overshoot * (float) Math.pow(cubic - 1.0f, 2.0));
    }

    private void updateTarget() {
        PlayerEntity player = mc.player;
        if (player == null || mc.world == null) {
            target = null;
            return;
        }

        LivingEntity bestTarget = null;
        double bestAngle = Double.MAX_VALUE;
        double bestDistanceSq = Double.MAX_VALUE;

        Vec3d eyePos = player.getEyePos();
        Vec3d lookVec = player.getRotationVec(1.0f).normalize();
        double maxRange = range.getValue();

        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof LivingEntity living)) continue;
            if (!isValidTarget(living)) continue;
            if (player.distanceTo(living) > maxRange) continue;

            if (aimAtClosestPlayer.getValue()) {
                if (!(living instanceof PlayerEntity)) continue;
                double distSq = player.squaredDistanceTo(living);
                if (distSq < bestDistanceSq) {
                    bestDistanceSq = distSq;
                    bestTarget = living;
                }
                continue;
            }

            Vec3d targetPos = living.getPos().add(0.0, living.getHeight() * 0.5, 0.0);
            Vec3d toTarget = targetPos.subtract(eyePos).normalize();
            double angle = Math.acos(MathHelper.clamp(lookVec.dotProduct(toTarget), -1.0, 1.0));
            if (angle < bestAngle) {
                bestAngle = angle;
                bestTarget = living;
            }
        }

        target = bestTarget;
    }

    private boolean isValidTarget(LivingEntity entity) {
        PlayerEntity player = mc.player;
        if (player == null || entity == null) return false;
        if (entity == player) return false;
        if (player.distanceTo(entity) > range.getValue()) return false;
        if (!player.canSee(entity)) return false;

        if (entity instanceof PlayerEntity p) {
            if (FriendManager.isFriend(p.getUuid()) && !friends.getValue()) return false;
            if (!players.getValue()) return false;
            if (entity.getArmor() <= 0 && !nakedPlayers.getValue()) return false;
            if (p.isCreative()) return false;
        } else {
            boolean isMob = entity instanceof HostileEntity
                    || entity instanceof AnimalEntity
                    || entity instanceof SlimeEntity;
            if (isMob && !mobs.getValue()) return false;
        }

        return !entity.isDead() && entity.isAlive();
    }

    @Override
    public void onEnable() {
        lastAimUpdateTime = System.currentTimeMillis();
        super.onEnable();
    }

    @Override
    public void onDisable() {
        target = null;
        lastAimUpdateTime = 0L;
        super.onDisable();
    }
}

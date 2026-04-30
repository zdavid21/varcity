package hack.skate.client.features.impl.combat;

import hack.skate.client.Skate;
import hack.skate.client.event.Subscribe;
import hack.skate.client.event.impl.EventTick;
import hack.skate.client.features.Category;
import hack.skate.client.features.Feature;
import hack.skate.client.features.FeatureInfo;
import hack.skate.client.features.impl.client.Teams;
import hack.skate.client.features.settings.impl.BoolSetting;
import hack.skate.client.features.settings.impl.FloatSetting;
import hack.skate.client.utils.rotation.RotationSnapUtil;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

@FeatureInfo(name = "AimAssist", description = "Smoothly assists aim on valid targets.", category = Category.COMBAT)
public final class AimAssist extends Feature {
    public FloatSetting range = new FloatSetting("Range", 3.2F, 1.0F, 40.0F, 0.1F);
    public BoolSetting players = new BoolSetting("Players", true);
    public BoolSetting aimAtClosestPlayer = new BoolSetting("Aim At Closest Player", false, o -> players.getValue());
    public BoolSetting nakedPlayers = new BoolSetting("Naked", true);
    public BoolSetting mobs = new BoolSetting("Mobs", false);
    public BoolSetting friends = new BoolSetting("Friends", false);
    public FloatSetting speed = new FloatSetting("Speed", 0.08F, 0.02F, 1.2F, 0.01F);
    public FloatSetting random = new FloatSetting("Random", 0.10F, 0.0F, 0.5F, 0.01F);
    public BoolSetting pauseEating = new BoolSetting("Pause Eating", true);

    private static LivingEntity target;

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

    private void aimAtTarget(ClientPlayerEntity player, LivingEntity target) {
        float spd = speed.getValue();
        float rnd = random.getValue();
        float currentSpeed = spd + (float) (Math.random() * rnd - rnd / 2.0F);

        Vec3d aimPos = target.getPos().add(0.0D, target.getStandingEyeHeight() * 0.9D, 0.0D);
        Vec3d vec = aimPos.subtract(player.getEyePos()).normalize();

        float targetYaw = (float) Math.toDegrees(Math.atan2(-vec.x, vec.z));
        float targetPitch = (float) Math.toDegrees(Math.asin(-vec.y));
        float currentYaw = player.getYaw();
        float currentPitch = player.getPitch();
        float yawDelta = MathHelper.wrapDegrees(targetYaw - currentYaw);
        float pitchDelta = MathHelper.wrapDegrees(targetPitch - currentPitch);

        float smoothYaw = currentYaw + yawDelta * currentSpeed;
        float smoothPitch = currentPitch + pitchDelta * currentSpeed;
        player.setYaw(RotationSnapUtil.applyGCD(smoothYaw, currentYaw));
        player.setPitch(MathHelper.clamp(RotationSnapUtil.applyGCD(smoothPitch, currentPitch), -90.0F, 90.0F));
    }

    private void updateTarget() {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null) {
            target = null;
            return;
        }

        LivingEntity bestTarget = null;
        double bestAngle = Double.MAX_VALUE;
        double bestDistanceSq = Double.MAX_VALUE;
        Vec3d eyePos = player.getEyePos();
        Vec3d lookVec = player.getRotationVec(1.0F).normalize();
        float maxRange = range.getValue();

        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof LivingEntity living)) {
                continue;
            }
            if (!isValidTarget(living)) {
                continue;
            }
            if (player.distanceTo(living) > maxRange) {
                continue;
            }

            if (aimAtClosestPlayer.getValue()) {
                if (!(living instanceof PlayerEntity)) {
                    continue;
                }
                double distSq = player.squaredDistanceTo(living);
                if (distSq < bestDistanceSq) {
                    bestDistanceSq = distSq;
                    bestTarget = living;
                }
                continue;
            }

            Vec3d targetPos = living.getPos().add(0.0D, living.getHeight() * 0.5D, 0.0D);
            Vec3d toTarget = targetPos.subtract(eyePos).normalize();
            double angle = Math.acos(MathHelper.clamp(lookVec.dotProduct(toTarget), -1.0D, 1.0D));

            if (angle < bestAngle) {
                bestAngle = angle;
                bestTarget = living;
            }
        }

        target = bestTarget;
    }

    private boolean isValidTarget(LivingEntity entity) {
        ClientPlayerEntity player = mc.player;
        if (player == null || entity == null) {
            return false;
        }

        if (entity instanceof ClientPlayerEntity) {
            return false;
        }

        if (player.distanceTo(entity) > range.getValue()) {
            return false;
        }

        if (!player.canSee(entity)) {
            return false;
        }

        if (entity instanceof PlayerEntity p) {
            Teams teams = Skate.featureManager.getFeatureByClass(Teams.class);
            if (teams != null && teams.isEnabled() && teams.isOnSameTeam(p) && !friends.getValue()) {
                return false;
            }

            if (!players.getValue()) {
                return false;
            }

            if (entity.getArmorVisibility() <= 0 && !nakedPlayers.getValue()) {
                return false;
            }

            if (p.isCreative()) {
                return false;
            }
        } else {
            boolean isMob = entity instanceof HostileEntity
                    || entity instanceof SlimeEntity
                    || entity instanceof VillagerEntity
                    || entity instanceof PassiveEntity;
            if (isMob && !mobs.getValue()) {
                return false;
            }
        }

        return !entity.isInvulnerable() && entity.isAlive() && !(entity instanceof ArmorStandEntity);
    }

    @Override
    public void onDisable() {
        target = null;
        super.onDisable();
    }
}

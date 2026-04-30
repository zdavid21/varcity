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
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

@FeatureInfo(name = "TriggerBot", description = "Automatically attacks valid targets in your crosshair.", category = Category.COMBAT)
public final class TriggerBot extends Feature {
    public FloatSetting range = new FloatSetting("Range", 3.2F, 1.0F, 6.0F, 0.1F);
    public BoolSetting players = new BoolSetting("Players", true);
    public BoolSetting nakedPlayers = new BoolSetting("Naked", true, o -> players.getValue());
    public BoolSetting mobs = new BoolSetting("Mobs", false);
    public BoolSetting friends = new BoolSetting("Friends", false);
    public BoolSetting pauseEating = new BoolSetting("Pause Eating", true);
    public BoolSetting critOnly = new BoolSetting("Crit Only", false);
    public BoolSetting onlyOnGround = new BoolSetting("Only On Ground", false, o -> !critOnly.getValue());

    @Subscribe
    public void onTick(EventTick event) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) {
            return;
        }

        if (pauseEating.getValue() && mc.player.isUsingItem()) {
            return;
        }

        if (onlyOnGround.getValue() && !mc.player.isOnGround()) {
            return;
        }

        HitResult hitResult = mc.crosshairTarget;
        if (!(hitResult instanceof EntityHitResult entityHitResult)) {
            return;
        }

        if (hitResult.getType() != HitResult.Type.ENTITY) {
            return;
        }

        Entity target = entityHitResult.getEntity();
        if (!(target instanceof LivingEntity living) || !isValidTarget(living)) {
            return;
        }

        if (mc.player.distanceTo(target) > range.getValue()) {
            return;
        }

        if (mc.player.getAttackCooldownProgress(0.0F) < 0.9F) {
            return;
        }

        if (critOnly.getValue() && !canDoCritical(mc.player, target)) {
            return;
        }

        mc.interactionManager.attackEntity(mc.player, target);
        mc.player.swingHand(Hand.MAIN_HAND);
    }

    private boolean isValidTarget(LivingEntity entity) {
        if (mc.player == null || entity == null || entity == mc.player) {
            return false;
        }

        if (!entity.isAlive() || entity.isInvulnerable() || entity instanceof ArmorStandEntity) {
            return false;
        }

        if (!mc.player.canSee(entity)) {
            return false;
        }

        if (entity instanceof PlayerEntity playerEntity) {
            if (!players.getValue()) {
                return false;
            }

            if (playerEntity.isCreative()) {
                return false;
            }

            if (entity.getArmorVisibility() <= 0 && !nakedPlayers.getValue()) {
                return false;
            }

            Teams teams = Skate.featureManager.getFeatureByClass(Teams.class);
            if (!friends.getValue() && teams != null && teams.isEnabled() && teams.isOnSameTeam(playerEntity)) {
                return false;
            }
            return true;
        }

        boolean isMob = entity instanceof HostileEntity
                || entity instanceof SlimeEntity
                || entity instanceof VillagerEntity
                || entity instanceof PassiveEntity;
        return !isMob || mobs.getValue();
    }

    private boolean canDoCritical(PlayerEntity player, Entity target) {
        return target instanceof LivingEntity
                && !player.isOnGround()
                && !player.isClimbing()
                && !player.isSubmergedInWater()
                && player.fallDistance >= 0.0F;
    }
}

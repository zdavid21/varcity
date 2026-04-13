package varcity.dev.features.impl.combat;

import varcity.dev.Varcity;
import varcity.dev.features.Category;
import varcity.dev.event.Subscribe;
import varcity.dev.event.impl.EventTick;
import varcity.dev.features.Feature;
import varcity.dev.features.FeatureInfo;
import varcity.dev.features.settings.impl.BoolSetting;
import varcity.dev.utils.MouseSimulation;
import varcity.dev.utils.TimerUtils;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.SwordItem;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.block.Blocks;
import org.lwjgl.glfw.GLFW;

@FeatureInfo(
        name = "Trigger Bot",
        description = "Automatically hits players for you",
        category = Category.COMBAT
)
public final class TriggerBot extends Feature {
    private final BoolSetting onLeftClick = new BoolSetting("On Left Click", false);
    private final BoolSetting clickSimulation = new BoolSetting("Click Simulation", false);
    private final BoolSetting prioritizeCrits = new BoolSetting("Prioritize Crits", true);
    private final BoolSetting onlyWeapon = new BoolSetting("Only Weapon", false);
    private final BoolSetting hitThroughWalls = new BoolSetting("Hit Through Walls", false);

    private final TimerUtils timer = new TimerUtils();
    private static final double REACH = 3.0;

    public TriggerBot() {
        addSettings(onLeftClick, clickSimulation, prioritizeCrits, onlyWeapon, hitThroughWalls);
    }

    @Subscribe
    public void onTick(EventTick event) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null || mc.currentScreen != null) return;
        if (onlyWeapon.getValue() && !(mc.player.getMainHandStack().getItem() instanceof SwordItem || mc.player.getMainHandStack().getItem() instanceof AxeItem))
            return;

        if (onLeftClick.getValue() && GLFW.glfwGetMouseButton(mc.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) != GLFW.GLFW_PRESS)
            return;

        if (!(mc.crosshairTarget instanceof EntityHitResult hit))
            return;

        Entity entity = hit.getEntity();

        if (!(entity instanceof PlayerEntity) || entity instanceof ArmorStandEntity)
            return;

        if (Varcity.friendManager.isFriend((PlayerEntity) entity))
            return;

        if (!hitThroughWalls.getValue() && !mc.player.canSee(entity))
            return;

        if (!entity.isAlive())
            return;

        // Extra validation - entity must be valid and not just spawned
        if (entity.age < 2)
            return;

        double distanceSq = mc.player.squaredDistanceTo(entity);
        if (distanceSq > REACH * REACH)
            return;

        if (!canAttackNow())
            return;

        // Prioritize crit windows, but still allow normal attacks when crits are not viable.
        if (prioritizeCrits.getValue() && shouldWaitForCritWindow())
            return;

        mc.interactionManager.attackEntity(mc.player, entity);
        mc.player.swingHand(Hand.MAIN_HAND);

        if (clickSimulation.getValue())
            MouseSimulation.mouseClick(GLFW.GLFW_MOUSE_BUTTON_LEFT);

        timer.reset();
    }

    private boolean shouldWaitForCritWindow() {
        boolean reasonForSkipCrit =
                mc.player.getAbilities().flying
                        || mc.player.isFallFlying()
                        || mc.player.hasStatusEffect(StatusEffects.BLINDNESS)
                        || mc.player.isClimbing()
                        || mc.player.isTouchingWater()
                        || mc.player.isInLava()
                        || mc.world.getBlockState(BlockPos.ofFloored(mc.player.getPos())).getBlock() == Blocks.COBWEB;

        // If crits are impossible in this state, don't block regular hits.
        if (reasonForSkipCrit)
            return false;

        // On ground: allow normal hits (non-crit) immediately.
        if (mc.player.isOnGround())
            return false;

        // Crit state: airborne and currently descending.
        if (!mc.player.isOnGround() && mc.player.fallDistance > 0.0f) {
            return false;
        }

        // Otherwise wait this tick and try to hit during the crit window.
        return true;
    }

    private boolean canAttackNow() {
        if (mc.player == null)
            return false;

        // Longer delay to prevent ghost hits
        if (!timer.delay(50)) // 50ms minimum between clicks
            return false;

        // Ensure full cooldown reset
        float cooldown = mc.player.getAttackCooldownProgress(0.0F);
        if (cooldown < 1.0F)
            return false;

        // Additional check - ensure we're not swinging already
        if (mc.player.handSwinging)
            return false;

        return true;
    }
}
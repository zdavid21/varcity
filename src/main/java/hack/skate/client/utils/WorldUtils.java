package hack.skate.client.utils;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

public final class WorldUtils implements MinecraftAccess {

    private WorldUtils() {}

    public static void hitEntity(Entity entity, boolean swing) {
        if (mc.player == null || mc.interactionManager == null) return;
        mc.interactionManager.attackEntity(mc.player, entity);
        if (swing) mc.player.swingHand(Hand.MAIN_HAND);
    }

    /**
     * Returns true when the shield holder's look direction is NOT facing the attacker
     * (i.e. the shield is facing away — hits will land).
     */
    public static boolean isShieldFacingAway(PlayerEntity holder) {
        if (mc.player == null) return true;
        Vec3d toAttacker = mc.player.getEyePos().subtract(holder.getEyePos()).normalize();
        Vec3d look = holder.getRotationVec(1.0f);
        return look.dotProduct(toAttacker) < 0.35;
    }
}

package hack.skate.client.utils.combat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import hack.skate.client.utils.MinecraftAccess;

/** Entity-only ray (blocks ignored), similar to Fabric {@code RaycastUtils#raycastIgnoringBlocks}. */
public final class TriggerBotRaycast implements MinecraftAccess {

    private TriggerBotRaycast() {
    }

    public static EntityHitResult raycastIgnoringBlocks(double reach, float tickDelta) {
        if (mc.player == null || mc.world == null) {
            return null;
        }
        Vec3d start = mc.player.getCameraPosVec(tickDelta);
        Vec3d dir = mc.player.getRotationVec(tickDelta);
        Vec3d end = start.add(dir.multiply(reach));
        Box sweep = mc.player.getBoundingBox().stretch(dir.multiply(reach)).expand(1.0, 1.0, 1.0);
        return ProjectileUtil.raycast(mc.player, start, end, sweep,
                e -> e instanceof LivingEntity && e != mc.player && !e.isSpectator() && e.canHit(),
                reach * reach);
    }
}

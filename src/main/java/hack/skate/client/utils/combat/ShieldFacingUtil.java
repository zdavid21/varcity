package hack.skate.client.utils.combat;

import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;

/** Mirrors Fabric {@code WorldUtils#isShieldFacingAway} for crit-through logic. */
public final class ShieldFacingUtil {

    private ShieldFacingUtil() {
    }

    /** True when {@code shieldHolder}'s look is not toward {@code attacker} (vulnerable angle). */
    public static boolean isShieldFacingAway(LivingEntity shieldHolder, LivingEntity attacker) {
        Vec3d toAttacker = attacker.getEyePos().subtract(shieldHolder.getEyePos()).normalize();
        Vec3d look = shieldHolder.getRotationVec(1.0f);
        return look.dotProduct(toAttacker) < 0.35;
    }
}

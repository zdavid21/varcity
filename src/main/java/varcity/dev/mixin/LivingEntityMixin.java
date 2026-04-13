package varcity.dev.mixin;


import com.google.common.annotations.VisibleForTesting;
import varcity.dev.Varcity;
import varcity.dev.event.EventManager;
import varcity.dev.event.impl.JumpListener;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Attackable;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value={LivingEntity.class}, priority=999)
public abstract class LivingEntityMixin extends Entity implements Attackable {

    public LivingEntityMixin(EntityType entityType, World world) {
        super(entityType, world);
    }

    @Shadow
    protected abstract float getJumpVelocity();

    

    /**
     * Overwrites LivingEntity#jump to expose a cancellable Jump event and allow
     * rotation adjustment for sprint jump strafing. Called when the local player jumps.
     * Also mirrors a redirect of getYaw() by substituting the yaw with the current
     * silent rotation yaw when MoveFix is enabled, equivalent to the requested pattern.
     *
     * @author Varcity
     * @reason Inject custom jump handling and apply MoveFix yaw in sprint impulse
     */
    @VisibleForTesting
    @Overwrite
    public void jump() {
        Vec3d vec3d = getVelocity();
        setVelocity(vec3d.x, getJumpVelocity(), vec3d.z);
        boolean sprinting = isSprinting();
        if (sprinting) {
            float f = this.getYaw();

            JumpListener.JumpEvent event = new JumpListener.JumpEvent(f);
            EventManager.fire(event);
            if (event.isCancelled()) {
                f = event.yaw;
            }
            if (sprinting) {
                float f2 = f * ((float)Math.PI / 180);
                setVelocity(getVelocity().add(-MathHelper.sin(f2) * 0.2f, 0.0, MathHelper.cos(f2) * 0.2f));
            }
        }
        velocityDirty = true;
    }

    
}
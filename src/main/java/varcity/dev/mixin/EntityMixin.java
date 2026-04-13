package varcity.dev.mixin;


import varcity.dev.Varcity;
import varcity.dev.event.EventManager;
import varcity.dev.event.impl.YawMoveFixListener;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Entity.class)
public abstract class EntityMixin {

	@Shadow
	public static Vec3d movementInputToVelocity(Vec3d movementInput, float speed, float yaw) {
		return null;
	}

	@Redirect(method = "updateVelocity", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;movementInputToVelocity(Lnet/minecraft/util/math/Vec3d;FF)Lnet/minecraft/util/math/Vec3d;"))
	private Vec3d redirectMovementInputToVelocity(Vec3d movementInput, float speed, float yaw) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if ((Object) this == mc.player) {
			// Keep the event hook, but MoveFix feature was removed.
			YawMoveFixListener.YawMoveFixEvent ev = new YawMoveFixListener.YawMoveFixEvent(yaw);
			EventManager.fire(ev);
			yaw = ev.getYaw();
		}
		return movementInputToVelocity(movementInput, speed, yaw);
	}
}


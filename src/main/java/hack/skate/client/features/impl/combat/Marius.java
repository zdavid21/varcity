package hack.skate.client.features.impl.combat;

import hack.skate.client.event.Subscribe;
import hack.skate.client.event.impl.EventRender3D;
import hack.skate.client.event.impl.EventTick;
import hack.skate.client.features.Category;
import hack.skate.client.features.Feature;
import hack.skate.client.features.impl.client.FriendManager;
import hack.skate.client.features.settings.impl.BoolSetting;
import hack.skate.client.mixin.MinecraftClientAccessor;
import hack.skate.client.config.ColorConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.awt.Color;

public final class Marius extends Feature {

    private final BoolSetting smartCrit = new BoolSetting("Smart Crit", false);
    
    private PlayerEntity currentTarget;
    
    // Public getter for RenderTargets
    public PlayerEntity getCurrentTarget() {
        return currentTarget;
    }

    public Marius() {
        super("\uD835\uDC13\uD835\uDC2B\uD835\uDC22\uD835\uDC20\uD835\uDC20\uD835\uDC1E\uD835\uDC2B\uD835\uDC01\uD835\uDC28\uD835\uDC2D", "Attacks entities you look at.", -1, Category.COMBAT);
    }

    @Subscribe
    public void onTick(EventTick event) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) return;
        if (mc.currentScreen != null) return;

        // Must be looking at an entity.
        if (!(mc.crosshairTarget instanceof EntityHitResult hit)) {
            currentTarget = null;
            return;
        }

        // Must be a player.
        if (!(hit.getEntity() instanceof PlayerEntity target)) {
            currentTarget = null;
            return;
        }

        // Skip friends, creative, spectators.
        if (FriendManager.isFriend(target.getUuid())) {
            currentTarget = null;
            return;
        }
        if (target.isCreative() || target.isSpectator()) {
            currentTarget = null;
            return;
        }
        
        // Store current target for rendering
        currentTarget = target;

        // Attack cooldown must be full.
        if (mc.player.getAttackCooldownProgress(0.0f) < 0.9f) return;

        // Smart Crit: only attack when on ground or when falling (crit).
        // Skip when rising in air (velocity.y > 0) or at jump peak (fallDistance == 0 while airborne).
        if (smartCrit.getValue()) {
            boolean falling = mc.player.getVelocity().y < -0.08 || mc.player.fallDistance > 0.1f;
            boolean onGround = mc.player.isOnGround();

            boolean invalidState =
                    mc.player.isClimbing() ||
                            mc.player.isTouchingWater() ||
                            mc.player.hasVehicle() ||
                            mc.player.isSpectator();

            // Allow:
            // - normal hits on ground
            // - crits while falling
            // Block everything else (jumping up, peak, weird states)
            if ((!onGround && !falling) || invalidState) {
                return;
            }
        }

        // Use vanilla doAttack — identical to a real left click, handles swing + packets.
        ((MinecraftClientAccessor) mc).execAttack();
    }
}

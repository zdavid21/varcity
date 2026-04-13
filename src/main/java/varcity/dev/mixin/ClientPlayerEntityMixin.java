package varcity.dev.mixin;

import com.mojang.authlib.GameProfile;
import varcity.dev.event.EventManager;
import varcity.dev.event.EventPhase;
import varcity.dev.event.impl.MovementPacketListener;
import varcity.dev.event.impl.PlayerTickListener;
import varcity.dev.event.impl.PlayerUpdateListener;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import varcity.dev.Varcity;

@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerEntityMixin extends AbstractClientPlayerEntity {

    @Shadow
    @Final
    protected MinecraftClient client;

    @Unique
    public float y;
    @Unique
    public float p;
    @Unique
    private float _origForward;
    @Unique
    private float _origSideways;
    @Unique
    private boolean _inputsModified;
    @Unique
    private boolean _movementInputsModified;
    @Unique
    private float _moveOrigForward;
    @Unique
    private float _moveOrigSideways;
    @Unique
    private int _airTicks;

    @Unique
    private boolean _ffApplied;
    @Unique
    private float _ffPrevYaw;
    @Unique
    private float _ffPrevPitch;


    public ClientPlayerEntityMixin(ClientWorld world, GameProfile profile) {
        super(world, profile);
    }

    private void applyMoveFixRemap(float currentYaw, float targetYaw, boolean sprintAware) {
        float origSide = client.player.input.movementSideways;
        float origForw = client.player.input.movementForward;
        // Use target - current so that pressing forward moves towards the target yaw
        float delta = (targetYaw - currentYaw) * (float)Math.PI / 180.0f;
        float cos = (float)Math.cos(delta);
        float sin = (float)Math.sin(delta);
        float newSide = origSide * cos + origForw * sin;
        float newForw = origForw * cos - origSide * sin;
        // Deadzone small jitter
        if (Math.abs(newSide) < 0.05f) newSide = 0f;
        if (Math.abs(newForw) < 0.05f) newForw = 0f;
        // Normalize to max length 1 to match vanilla
        float len = (float)Math.sqrt(newSide * newSide + newForw * newForw);
        if (len > 1f) { newSide /= len; newForw /= len; }
        // General airborne lateral cap to reduce strafe flags
        if (!client.player.isOnGround()) {
            if (Math.abs(newSide) > 0.2f) newSide = Math.copySign(0.2f, newSide);
            float len2 = (float)Math.sqrt(newSide * newSide + newForw * newForw);
            if (len2 > 1.0f) { newSide /= len2; newForw /= len2; }
        }
        // Clamp to [-1,1]
        newSide = Math.max(-1f, Math.min(1f, newSide));
        newForw = Math.max(-1f, Math.min(1f, newForw));
        client.player.input.movementSideways = newSide;
        client.player.input.movementForward = newForw;
    }

    // Remap inputs at movement-time so physics uses corrected values
    @Inject(method = "tickMovement", at = @At("HEAD"))
    private void onTickMovementHead(CallbackInfo ci) {
        // Track air ticks for strict jump constraints
        if (client.player != null) {
            if (client.player.isOnGround()) {
                _airTicks = 0;
            } else {
                if (_airTicks < 20) _airTicks++;
            }
        }
        _movementInputsModified = false;
    }

    @Inject(method = "tickMovement", at = @At("RETURN"))
    private void onTickMovementReturn(CallbackInfo ci) {
        if (_movementInputsModified) {
            client.player.input.movementForward = _moveOrigForward;
            client.player.input.movementSideways = _moveOrigSideways;
            _movementInputsModified = false;
        }
        if (_ffApplied) {
            client.player.setYaw(_ffPrevYaw);
            client.player.setPitch(_ffPrevPitch);
            _ffApplied = false;
        }
    }

    @Inject(method = "sendMovementPackets", at = @At("HEAD"))
    private void onSendMovementPackets(CallbackInfo ci) {
        y = getYaw();
        p = getPitch();
        PlayerUpdateListener.PlayerUpdateEvent playerUpdateEvent = new PlayerUpdateListener.PlayerUpdateEvent(y,p);
        playerUpdateEvent.setStage(EventPhase.PRE);
        EventManager.fire(playerUpdateEvent);

        MovementPacketListener.MovementPacketEvent movementPacketEvent = new MovementPacketListener.MovementPacketEvent(client.player.getX(),client.player.getY(),
                client.player.getZ(),client.player.getYaw(),client.player.getPitch(),client.player.isOnGround());
        EventManager.fire(movementPacketEvent);
        if (playerUpdateEvent.isCancelled()){
            setYaw(playerUpdateEvent.getYaw());
            setPitch(playerUpdateEvent.getPitch());
            // Sync body and head to silent rotation to avoid server desync/flags
            this.setBodyYaw(getYaw());
            this.setHeadYaw(getYaw());
            _inputsModified = false;
        } else {
            _inputsModified = false;
        }
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void onPlayerTick(CallbackInfo ci) {
        EventManager.fire(new PlayerTickListener.PlayerTickEvent());
    }

    @Inject(method = "sendMovementPackets", at = @At("RETURN"))
    private void onSendMovementPacketsPost(CallbackInfo ci) {
        PlayerUpdateListener.PlayerUpdateEvent playerUpdateEvent = new PlayerUpdateListener.PlayerUpdateEvent(y,p);
        playerUpdateEvent.setStage(EventPhase.POST);
        EventManager.fire(playerUpdateEvent);
        if (playerUpdateEvent.isCancelled()){
            setYaw(y);
            setPitch(p);
            this.setBodyYaw(getYaw());
            this.setHeadYaw(getYaw());
            if (_inputsModified) {
                client.player.input.movementForward = _origForward;
                client.player.input.movementSideways = _origSideways;
                _inputsModified = false;
            }
        } else if (_inputsModified) {
            client.player.input.movementForward = _origForward;
            client.player.input.movementSideways = _origSideways;
            _inputsModified = false;
        }
    }

    @Shadow
    public abstract float getYaw(float var1);

    @Shadow
    public abstract float getPitch(float var1);
}
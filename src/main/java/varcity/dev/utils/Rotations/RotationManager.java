package varcity.dev.managers;


import varcity.dev.Varcity;
import varcity.dev.event.EventManager;
import varcity.dev.event.Subscribe;
import varcity.dev.event.Subscriber;
import varcity.dev.event.impl.JumpListener;
import varcity.dev.event.impl.PlayerTickListener;
import varcity.dev.event.impl.PlayerUpdateListener;
import varcity.dev.event.impl.JumpListener.JumpEvent;
import varcity.dev.event.impl.PlayerUpdateListener.PlayerUpdateEvent;
import varcity.dev.utils.Rotations.Rotation;
import varcity.dev.utils.Rotations.SilentRotation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;

public class RotationManager implements PlayerTickListener, JumpListener, PlayerUpdateListener, Subscriber {
    public Rotation rotation;
    public Rotation prevRotation;
    public ArrayList<SilentRotation> rotations = new ArrayList<>();

    // Anti-flag constraints
    private static final float MAX_YAW_DELTA_PER_TICK = 35.0f;   // degrees
    private static final float MAX_PITCH_DELTA_PER_TICK = 30.0f; // degrees

    public RotationManager() {
        EventManager.add(PlayerTickListener.class, this);
        EventManager.add(JumpListener.class, this);
        EventManager.add(PlayerUpdateListener.class, this);
        // Ensure EventBus @Subscribe methods are invoked
        Varcity.EVENT_BUS.register(this);
    }

    @Override
    @Subscribe
    public void onPlayerTick() {
        Rotation latest = null;
        for (SilentRotation provider : this.rotations) {
            Rotation next = provider.getRotation();
            if (next != null) {
                latest = next;
            }
        }
        if (latest != null) {
            this.prevRotation = this.rotation;
            this.rotation = latest;
        } else {
            this.prevRotation = this.rotation;
            this.rotation = null;
        }
    }
    
    @Override
    @Subscribe
    public void onPlayerUpdate(PlayerUpdateEvent event) {
        // Pull the freshest provided rotation right before packets are built
        Rotation latest = null;
        for (SilentRotation provider : this.rotations) {
            Rotation next = provider.getRotation();
            if (next != null) {
                latest = next;
                break; // Use the first non-null rotation
            }
        }
        if (latest != null) {
            // Constrain deltas per tick to avoid large, illegal jumps
            float constrainedYaw = (float) latest.yaw();
            float constrainedPitch = (float) latest.pitch();
            if (this.rotation != null) {
                float currentYaw = (float) this.rotation.yaw();
                float currentPitch = (float) this.rotation.pitch();
                float deltaYaw = MathHelper.wrapDegrees(constrainedYaw - currentYaw);
                float deltaPitch = MathHelper.clamp(constrainedPitch - currentPitch, -180.0f, 180.0f);
                if (deltaYaw > MAX_YAW_DELTA_PER_TICK) deltaYaw = MAX_YAW_DELTA_PER_TICK;
                if (deltaYaw < -MAX_YAW_DELTA_PER_TICK) deltaYaw = -MAX_YAW_DELTA_PER_TICK;
                if (deltaPitch > MAX_PITCH_DELTA_PER_TICK) deltaPitch = MAX_PITCH_DELTA_PER_TICK;
                if (deltaPitch < -MAX_PITCH_DELTA_PER_TICK) deltaPitch = -MAX_PITCH_DELTA_PER_TICK;
                constrainedYaw = currentYaw + deltaYaw;
                constrainedPitch = currentPitch + deltaPitch;
            }

            // Quantize to vanilla mouse sensitivity step
            float step = getMouseQuantStep();
            if (step > 0.0f) {
                if (this.rotation != null) {
                    float baseYaw = (float) this.rotation.yaw();
                    float basePitch = (float) this.rotation.pitch();
                    float qYawDelta = MathHelper.wrapDegrees(constrainedYaw - baseYaw);
                    float qPitchDelta = constrainedPitch - basePitch;
                    qYawDelta = qYawDelta - (qYawDelta % step);
                    qPitchDelta = qPitchDelta - (qPitchDelta % step);
                    constrainedYaw = baseYaw + qYawDelta;
                    constrainedPitch = basePitch + qPitchDelta;
                }
            }

            this.prevRotation = this.rotation;
            this.rotation = new Rotation(constrainedYaw, constrainedPitch);
            event.setYaw(constrainedYaw);
            event.setPitch(MathHelper.clamp(constrainedPitch, -90.0f, 90.0f));
            event.cancel();
        }
    }

    @Override
    @Subscribe
    public void onJump(JumpEvent event) {
        if (this.rotation != null) {
            Rotation rotation = this.rotation;
            event.yaw = (float) rotation.yaw();
            event.cancel();
        }
    }

    public void addRotation(SilentRotation iRotatable) {
        this.rotations.add(iRotatable);
    }
    public void removeRotation(SilentRotation iRotatable) {
        this.rotations.remove(iRotatable);
    }
    public float getYaw(float tickDelta) {
        if (this.rotation == null || this.prevRotation == null) return 0f;
        return tickDelta == 1.0F ? (float) this.rotation.yaw() : MathHelper.lerpAngleDegrees(tickDelta, (float) this.prevRotation.yaw(), (float) this.rotation.yaw());
    }
    public float getPitch(float tickDelta) {
        if (this.rotation == null || this.prevRotation == null) return 0f;
        return tickDelta == 1.0F ? (float) this.rotation.pitch() : MathHelper.lerpAngleDegrees(tickDelta, (float) this.prevRotation.pitch(), (float) this.rotation.pitch());
    }

    private float getMouseQuantStep() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.options == null) return 0.0f;
        float sensitivity = mc.options.getMouseSensitivity().getValue().floatValue();
        float f = sensitivity * 0.6f + 0.2f;
        return f * f * f * 8.0f;
    }
}
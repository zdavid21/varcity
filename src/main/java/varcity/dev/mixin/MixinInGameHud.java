package varcity.dev.mixin;

import varcity.dev.Varcity;
import varcity.dev.enforcement.EnforcementManager;
import varcity.dev.event.impl.EventRender2D;
import varcity.dev.event.impl.HudEvent;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.MinecraftClient;

@Mixin(InGameHud.class)
public class MixinInGameHud {
    @Inject(at = @At("HEAD"), method = "render", cancellable = true)
    public void render(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        if (EnforcementManager.restricted()) {
            context.drawCenteredTextWithShadow(MinecraftClient.getInstance().textRenderer,
                    "Access restricted. Contact support.",
                    context.getScaledWindowWidth() / 2,
                    20,
                    0xFF5555);
            String ref = EnforcementManager.referenceId();
            if (ref != null && !ref.isBlank()) {
                context.drawCenteredTextWithShadow(MinecraftClient.getInstance().textRenderer,
                        "Reference: " + ref,
                        context.getScaledWindowWidth() / 2,
                        34,
                        0xFFFFFF);
            }
            ci.cancel();
            return;
        }
        EventRender2D event = new EventRender2D(context.getScaledWindowWidth(), context.getScaledWindowHeight(), context.getMatrices(), tickCounter.getTickDelta(true), context);
        Varcity.EVENT_BUS.post(event);
        // Compatibility-style HUD event (for older module ports).
        Varcity.EVENT_BUS.post(new HudEvent(context, tickCounter.getTickDelta(true)));
        if (event.isCancelled()) ci.cancel();
    }
}

package varcity.dev.screens.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import varcity.dev.enforcement.EnforcementManager;

public final class EnforcementScreen extends Screen {
    private final EnforcementManager enforcementManager;
    private TextFieldWidget appealInput;
    private String statusMessage = "";

    public EnforcementScreen(EnforcementManager enforcementManager) {
        super(Text.literal("Access Restricted"));
        this.enforcementManager = enforcementManager;
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int y = this.height / 2 - 20;

        this.appealInput = new TextFieldWidget(this.textRenderer, centerX - 120, y + 30, 240, 20, Text.literal("Appeal message"));
        this.appealInput.setPlaceholder(Text.literal("Explain your appeal briefly"));
        this.addSelectableChild(this.appealInput);

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Retry"), button -> {
            enforcementManager.refresh();
            if (!EnforcementManager.restricted()) {
                this.close();
            } else {
                statusMessage = "Still restricted.";
            }
        }).dimensions(centerX - 120, y + 60, 115, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Submit Appeal"), button -> {
            String message = appealInput.getText() == null ? "" : appealInput.getText().trim();
            if (message.isBlank()) {
                statusMessage = "Appeal message is required.";
                return;
            }
            var result = enforcementManager.submitAppeal(message);
            statusMessage = result.success() ? "Appeal submitted." : "Appeal failed: " + result.errorCode();
        }).dimensions(centerX + 5, y + 60, 115, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int centerX = this.width / 2;
        int y = this.height / 2 - 60;
        context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Access restricted. Contact support."), centerX, y, 0xFF5555);
        context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Ref: " + EnforcementManager.referenceId()), centerX, y + 15, 0xFFFFFF);
        context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Reason: " + EnforcementManager.reason()), centerX, y + 30, 0xFFFFFF);
        if (!statusMessage.isBlank()) {
            context.drawCenteredTextWithShadow(this.textRenderer, Text.literal(statusMessage), centerX, y + 95, 0xAAAAAA);
        }
        this.appealInput.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return !EnforcementManager.restricted();
    }
}

package hack.skate.client.core;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public class AuthScreen extends Screen {

    private TextFieldWidget usernameField;
    private ButtonWidget    loginButton;
    private String          lastLoginFailHint = "";

    public AuthScreen() {
        super(Text.literal("Authentication"));
    }

    @Override
    protected void init() {
        int fieldWidth  = 200;
        int fieldHeight = 20;
        int fieldX      = this.width  / 2 - fieldWidth / 2;
        int panelH      = 160;
        int panelY      = this.height / 2 - panelH / 2;
        int fieldY      = panelY + 60;

        this.usernameField = new TextFieldWidget(
                this.textRenderer, fieldX, fieldY, fieldWidth, fieldHeight,
                Text.literal("Username"));
        this.usernameField.setMaxLength(80);
        this.usernameField.setPlaceholder(Text.literal("Username or license key"));

        this.loginButton = ButtonWidget.builder(
                Text.literal("Login"), button -> this.onLoginButtonClick())
                .dimensions(fieldX, fieldY + 26, fieldWidth, fieldHeight)
                .build();

        this.addSelectableChild(this.usernameField);
        this.addDrawableChild(this.loginButton);
        this.setInitialFocus(this.usernameField);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        // 1. Solid black full-screen backdrop — drawn first so nothing bleeds through
        context.fill(0, 0, this.width, this.height, 0xFF000000);

        int panelW = 320;
        int panelH = 160;
        int panelX = this.width  / 2 - panelW / 2;
        int panelY = this.height / 2 - panelH / 2;

        // 2. Solid dark panel
        context.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xFF1A1A1A);
        // 3. White border
        context.drawBorder(panelX, panelY, panelW, panelH, 0xFFFFFFFF);

        // 4. Title — pure white, large shadow
        context.drawCenteredTextWithShadow(this.textRenderer,
                Text.literal("Authentication Required"),
                this.width / 2, panelY + 14, 0xFFFFFFFF);

        // 5. Subtitle — light grey
        context.drawCenteredTextWithShadow(this.textRenderer,
                Text.literal("Enter your username or license key"),
                this.width / 2, panelY + 28, 0xFFDDDDDD);

        // 6. Widgets
        super.render(context, mouseX, mouseY, delta);
        this.usernameField.render(context, mouseX, mouseY, delta);

        // 7. Error text — bright red below panel
        if (!this.lastLoginFailHint.isEmpty()) {
            int errY = panelY + panelH + 8;
            int line = 0;
            for (String segment : this.lastLoginFailHint.split("\n")) {
                String s = segment.strip();
                if (!s.isEmpty() && line < 4) {
                    context.drawCenteredTextWithShadow(this.textRenderer,
                            Text.literal(s), this.width / 2,
                            errY + line * 12, 0xFFFF4444);
                    line++;
                }
            }
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 257 || keyCode == 335) {
            this.onLoginButtonClick();
            return true;
        }
        return this.usernameField.keyPressed(keyCode, scanCode, modifiers)
                || super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        return this.usernameField.charTyped(chr, modifiers)
                || super.charTyped(chr, modifiers);
    }

    private void onLoginButtonClick() {
        this.lastLoginFailHint = "";
        String username = this.usernameField.getText().trim();
        if (username.isEmpty()) {
            this.lastLoginFailHint = "Enter your username or license key.";
            return;
        }
        ClientProfile.USERNAME.setValue(username);
        if (ClientAuth.getInstance().authenticate(username)) {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client != null) client.setScreen(null);
            return;
        }
        String hint = ConnectionManager.getLoginFeedbackHint();
        this.lastLoginFailHint = (hint != null && !hint.isBlank())
                ? hint
                : "Login failed. Check your username or license key.";
    }

    @Override
    public void close() {
        // Block closing without authenticating
    }
}

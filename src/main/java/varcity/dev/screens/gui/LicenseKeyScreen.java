package varcity.dev.screens.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import varcity.dev.auth.AuthCache;
import varcity.dev.auth.SimpleLicenseGuard;
import varcity.dev.Varcity;

public class LicenseKeyScreen extends Screen {
    private final SimpleLicenseGuard guard;
    private TextFieldWidget keyField;
    private String statusMessage = "";
    private boolean statusError = false;
    private boolean isAuthenticating = false;
    private int ticks = 0;
    private final Screen parent;
    private boolean rememberMe = false;
    private int checkboxX;
    private int checkboxY;
    private boolean autoLoginAttempted = false;
    
    
    public LicenseKeyScreen(SimpleLicenseGuard guard) {
        this(guard, null);
    }
    
    public LicenseKeyScreen(SimpleLicenseGuard guard, Screen parent) {
        super(Text.literal("Varcity+ Authentication"));
        this.guard = guard;
        this.parent = parent;
        this.rememberMe = AuthCache.hasStoredCredentials();
    }
    
    @Override
    protected void init() {
        int centerX = this.width / 2;
        int centerY = this.height / 2;
        
        // License key input
        this.keyField = new TextFieldWidget(
            this.textRenderer,
            centerX - 100,
            centerY - 10,
            200,
            20,
            Text.literal("License Key")
        );
        this.keyField.setMaxLength(256);
        this.keyField.setPlaceholder(Text.literal("Enter license key"));
        this.addSelectableChild(this.keyField);
        this.addDrawableChild(this.keyField);
        
        // Checkbox position
        this.checkboxX = centerX - 100;
        this.checkboxY = centerY + 20;
        
        // Authenticate button
        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("Authenticate").styled(s -> s.withBold(true).withColor(Formatting.GREEN)),
            button -> authenticate()
        ).dimensions(centerX - 100, centerY + 50, 200, 20).build());
        
        // Attempt auto-login
        if (!autoLoginAttempted) {
            autoLoginAttempted = true;
            new Thread(() -> {
                attemptAutoLogin();
            }).start();
        }
    }
    
    private void attemptAutoLogin() {
        String savedKey = AuthCache.loadCredentials();
        if (savedKey != null && !savedKey.isEmpty()) {
            MinecraftClient.getInstance().execute(() -> {
                this.keyField.setText(savedKey);
                this.statusMessage = "Auto-authenticating...";
                this.statusError = false;
            });
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
            authenticateWithKey(savedKey);
        }
    }
    
    private void authenticate() {
        if (isAuthenticating) return;
        String key = this.keyField.getText().trim();
        if (key.isEmpty()) {
            this.statusMessage = "Please enter a license key";
            this.statusError = true;
            return;
        }
        authenticateWithKey(key);
    }
    
    private void authenticateWithKey(String key) {
        if (isAuthenticating) return;
        isAuthenticating = true;
        this.statusMessage = "Authenticating...";
        this.statusError = false;
        
        new Thread(() -> {
            // Save to AuthCache if remember me is checked
            if (rememberMe) {
                AuthCache.saveCredentials(key);
            } else {
                AuthCache.clearCredentials();
            }
            
            // Also save to SimpleLicenseGuard
            try {
                guard.saveLicenseKey(key);
            } catch (Exception e) {
                System.err.println("Failed to save license: " + e.getMessage());
            }
            
            SimpleLicenseGuard.GuardResult result = guard.enforce();
            MinecraftClient.getInstance().execute(() -> {
                if (result.allowed()) {
                    onActivationSuccess();
                } else {
                    statusMessage = result.message();
                    statusError = true;
                    isAuthenticating = false;
                    // Clear cache if auto-login failed
                    if (autoLoginAttempted && AuthCache.hasStoredCredentials()) {
                        AuthCache.clearCredentials();
                        rememberMe = false;
                    }
                }
            });
        }).start();
    }
    
    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        ticks++;
        
        // Dark background
        context.fill(0, 0, this.width, this.height, 0xFF000000);
        
        int centerX = this.width / 2;
        int centerY = this.height / 2;
        
        // Title
        String title = "Varcity+";
        int titleX = centerX - this.textRenderer.getWidth(title) / 2;
        context.drawTextWithShadow(this.textRenderer, Text.literal(title).styled(s -> s.withColor(Formatting.GREEN)), titleX, centerY - 60, 0x4AE084);
        
        // Subtitle
        String subtitle = "Authentication";
        int subtitleX = centerX - this.textRenderer.getWidth(subtitle) / 2;
        context.drawTextWithShadow(this.textRenderer, Text.literal(subtitle), subtitleX, centerY - 40, 0xAAAAAA);
        
        // Checkbox
        int checkboxSize = 12;
        context.fill(this.checkboxX, this.checkboxY, this.checkboxX + checkboxSize, this.checkboxY + checkboxSize, 0xFF444444);
        context.fill(this.checkboxX, this.checkboxY, this.checkboxX + checkboxSize, this.checkboxY + 1, 0xFFFFFFFF);
        context.fill(this.checkboxX, this.checkboxY, this.checkboxX + 1, this.checkboxY + checkboxSize, 0xFFFFFFFF);
        context.fill(this.checkboxX + checkboxSize - 1, this.checkboxY, this.checkboxX + checkboxSize, this.checkboxY + checkboxSize, 0xFFFFFFFF);
        context.fill(this.checkboxX, this.checkboxY + checkboxSize - 1, this.checkboxX + checkboxSize, this.checkboxY + checkboxSize, 0xFFFFFFFF);
        
        if (rememberMe) {
            context.fill(this.checkboxX + 2, this.checkboxY + 2, this.checkboxX + checkboxSize - 2, this.checkboxY + checkboxSize - 2, 0xFF4AE084);
        }
        context.drawTextWithShadow(this.textRenderer, "Remember Me", this.checkboxX + checkboxSize + 5, this.checkboxY + 2, 0xAAAAAA);
        
        // Status message
        if (!statusMessage.isEmpty()) {
            int statusColor = statusError ? 0xFFFF5555 : 0xFF4AE084;
            if (isAuthenticating) {
                float pulse = (float)(Math.sin(ticks * 0.1) * 0.3 + 0.7);
                int alpha = (int)(pulse * 255);
                statusColor = (statusColor & 0xFFFFFF) | (alpha << 24);
            }
            int statusX = centerX - this.textRenderer.getWidth(statusMessage) / 2;
            context.drawTextWithShadow(this.textRenderer, statusMessage, statusX, centerY + 80, statusColor);
        }
        
        // Loading dots
        if (isAuthenticating) {
            String dots = ".".repeat(ticks / 10 % 4);
            int dotsX = centerX - this.textRenderer.getWidth(dots) / 2;
            context.drawTextWithShadow(this.textRenderer, dots, dotsX, centerY + 95, 0xFF4AE084);
        }
        
        // Footer
        String footer = "Powered by Varcity";
        int footerX = centerX - this.textRenderer.getWidth(footer) / 2;
        context.drawTextWithShadow(this.textRenderer, footer, footerX, this.height - 30, 0x555555);
        
        super.render(context, mouseX, mouseY, delta);
    }
    
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int checkboxSize = 12;
        if (mouseX >= this.checkboxX && mouseX <= this.checkboxX + checkboxSize + 80 && 
            mouseY >= this.checkboxY && mouseY <= this.checkboxY + checkboxSize) {
            this.rememberMe = !this.rememberMe;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
    
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 257 || keyCode == 335) { // Enter or Numpad Enter
            authenticate();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
    
    private void onActivationSuccess() {
        statusMessage = "License activated!";
        statusError = false;
        isAuthenticating = false;
        Varcity.INSTANCE.onLicenseActivated();
        
        // Close screen after delay
        new Thread(() -> {
            try {
                Thread.sleep(1500);
                MinecraftClient.getInstance().execute(() -> {
                    MinecraftClient.getInstance().setScreen(parent);
                });
            } catch (InterruptedException e) {
                // Ignore
            }
        }).start();
    }
    
    @Override
    public boolean shouldPause() {
        return false;
    }
}

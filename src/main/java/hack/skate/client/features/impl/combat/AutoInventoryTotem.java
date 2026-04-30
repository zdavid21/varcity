package hack.skate.client.features.impl.combat;

import hack.skate.client.event.Subscribe;
import hack.skate.client.event.impl.EventTick;
import hack.skate.client.features.Category;
import hack.skate.client.features.Feature;
import hack.skate.client.features.FeatureInfo;
import hack.skate.client.features.settings.impl.IntSetting;
import hack.skate.client.features.settings.impl.ModeSetting;
import hack.skate.client.utils.InventoryUtils;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

@FeatureInfo(name = "AutoInventoryTotem", description = "Auto-opens inventory and equips totems.", category = Category.COMBAT)
public final class AutoInventoryTotem extends Feature {
    public ModeSetting mode = new ModeSetting("Mode", "Blatant", "Blatant", "Random");
    public IntSetting delay = new IntSetting("Delay", 0, 0, 20, "t");

    private int actionClock = -1;
    private boolean openedByModule;

    @Subscribe
    public void onTick(EventTick event) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) {
            return;
        }

        if (mc.player.isSpectator() || !mc.player.isAlive()) {
            resetState();
            return;
        }

        if (shouldOpenScreen()) {
            mc.setScreen(new InventoryScreen(mc.player));
            openedByModule = true;
            return;
        }

        if (!(mc.currentScreen instanceof InventoryScreen inventoryScreen)) {
            resetState();
            return;
        }

        if (actionClock == -1) {
            actionClock = delay.getValue();
        }

        if (actionClock > 0) {
            actionClock--;
            return;
        }

        if (tryFillOffhand(inventoryScreen)) {
            actionClock = delay.getValue();
            return;
        }

        if (openedByModule) {
            mc.setScreen(null);
            openedByModule = false;
        }
    }

    private boolean tryFillOffhand(InventoryScreen inventoryScreen) {
        if (mc.player.getOffHandStack().getItem() == Items.TOTEM_OF_UNDYING) {
            return false;
        }

        int slot = getSourceTotemSlot();
        if (slot == -1) {
            return false;
        }

        mc.interactionManager.clickSlot(
                inventoryScreen.getScreenHandler().syncId,
                slot,
                40,
                SlotActionType.SWAP,
                mc.player
        );
        return true;
    }

    private int getSourceTotemSlot() {
        return mode.is("Random") ? InventoryUtils.findRandomTotemSlot() : InventoryUtils.findTotemSlot();
    }

    private boolean shouldOpenScreen() {
        if (mc.currentScreen != null) {
            return false;
        }

        boolean hasSupply = InventoryUtils.countItemExceptHotbar(item -> item == Items.TOTEM_OF_UNDYING) > 0;
        if (!hasSupply) {
            return false;
        }

        return mc.player.getOffHandStack().getItem() != Items.TOTEM_OF_UNDYING;
    }

    private void resetState() {
        actionClock = -1;
        openedByModule = false;
    }

    @Override
    public void onDisable() {
        resetState();
        super.onDisable();
    }
}

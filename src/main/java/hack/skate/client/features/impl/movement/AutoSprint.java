package hack.skate.client.features.impl.movement;

import hack.skate.client.event.Subscribe;
import hack.skate.client.event.impl.EventMove;
import hack.skate.client.features.Feature;
import hack.skate.client.features.Category;
import hack.skate.client.utils.EncryptedString;

public class AutoSprint extends Feature {
    public AutoSprint() {
        super(EncryptedString.of("Sprint").toString(), EncryptedString.of("Sprints for u").toString(), -1, Category.MOVEMENT);
    }

    @Override
    public void onDisable() {
        if (mc.player != null) {
            mc.player.setSprinting(false);
        }
        super.onDisable();
    }

    @Subscribe
    public void onMove(EventMove event) {
        if (mc.player == null) return;

        mc.options.sprintKey.setPressed(true);
    }
}

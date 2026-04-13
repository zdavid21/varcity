package varcity.dev.features.impl.movement;

import varcity.dev.event.Subscribe;
import varcity.dev.event.impl.EventMove;
import varcity.dev.features.Category;
import varcity.dev.features.Feature;
import varcity.dev.features.FeatureInfo;

@FeatureInfo(name = "Sprint", description = "Sprints for u", category = Category.MOVEMENT)
public class Sprint extends Feature {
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

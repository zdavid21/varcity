package varcity.dev.features.impl.client;

import varcity.dev.features.Category;
import varcity.dev.features.Feature;
import varcity.dev.features.FeatureInfo;
import varcity.dev.Varcity;

@FeatureInfo(name = "SelfDestruct", description = "Removes the client from your game", category = Category.CLIENT)
public class SelfDestruct extends Feature {

    public SelfDestruct() {
    }

    @Override
    public void onEnable() {
        super.onEnable();
        Varcity.onDestruct();
    }
} 
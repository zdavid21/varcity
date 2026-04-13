package varcity.dev.features;

import varcity.dev.features.impl.client.ClickGUI;
import varcity.dev.features.impl.client.Friends;
import varcity.dev.features.impl.client.SelfDestruct;
import varcity.dev.features.impl.combat.AimAssist;
import varcity.dev.features.impl.combat.TriggerBot;
import varcity.dev.features.impl.render.TargetESP;
import varcity.dev.features.impl.movement.Sprint;
import varcity.dev.features.impl.render.HUD;

import lombok.Getter;

import java.util.ArrayList;

@Getter
public class FeatureManager {
    private final ArrayList<Feature> features = new ArrayList<>();

    public void initialize() {
        features.add(new Sprint());
        features.add(new HUD());
        features.add(new ClickGUI());
        Friends friends = new Friends();
        features.add(friends);
        features.add(new SelfDestruct());
        features.add(new TargetESP());
        features.add(new TriggerBot());
        features.add(new AimAssist());

        // Friends should be on by default so combat modules respect it.
        friends.setEnabled(true);

        features.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
    }

    public <T extends Feature> T getFeatureByClass(Class<T> featureClass) {
        return featureClass.cast(features.stream()
                .filter(feature -> feature.getClass().equals(featureClass))
                .findFirst()
                .orElse(null));
    }
}

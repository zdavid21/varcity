package hack.skate.client.features;

import hack.skate.client.features.impl.combat.MariusAssist;
import hack.skate.client.features.impl.combat.Marius;
import lombok.Getter;

import java.util.ArrayList;

import hack.skate.client.features.impl.client.ClickGUI;
import hack.skate.client.features.impl.client.Friends;
import hack.skate.client.features.impl.client.Mariusv2;
import hack.skate.client.features.impl.client.Teams;
import hack.skate.client.features.impl.combat.AutoInventoryTotem;
import hack.skate.client.features.impl.movement.AutoSprint;
import hack.skate.client.features.impl.player.Nuker;
import hack.skate.client.features.impl.render.HUD;
import hack.skate.client.features.impl.render.Nametags;
import hack.skate.client.features.impl.render.Notifications;
import hack.skate.client.features.impl.render.RenderTargets;

@Getter
public class FeatureManager {
    private final ArrayList<Feature> features = new ArrayList<>();

    public void initialize() {
        features.add(new AutoSprint());
        features.add(new HUD());
        features.add(new Notifications());
        features.add(new ClickGUI());
        features.add(new Friends());
        features.add(new MariusAssist());
        features.add(new AutoInventoryTotem());
        features.add(new Teams());
        features.add(new Nametags());
        features.add(new Nuker());
        features.add(new Marius());
        features.add(new Mariusv2());
        features.add(new RenderTargets());

        features.forEach(Feature::initSettings);
        features.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));

        Notifications notifications = getFeatureByClass(Notifications.class);
        if (notifications != null && !notifications.isEnabled()) {
            notifications.setEnabled(true);
        }

        Friends friends = getFeatureByClass(Friends.class);
        if (friends != null && !friends.isEnabled()) {
            friends.setEnabled(true);
        }
    }

    public <T extends Feature> T getFeatureByClass(Class<T> featureClass) {
        return featureClass.cast(features.stream()
                .filter(feature -> feature.getClass().equals(featureClass))
                .findFirst()
                .orElse(null));
    }
}

package hack.skate.client.features.impl.client;

import hack.skate.client.features.Feature;
import hack.skate.client.features.settings.impl.BoolSetting;
import hack.skate.client.features.Category;
import hack.skate.client.utils.EncryptedString;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.scoreboard.Team;

public class Teams extends Feature {
    public BoolSetting colorCheck     = new BoolSetting(EncryptedString.of("Color Check").toString(),      true);
    public BoolSetting nameCheck      = new BoolSetting(EncryptedString.of("Name Check").toString(),       false);
    public BoolSetting scoreboardCheck = new BoolSetting(EncryptedString.of("Scoreboard Check").toString(), true);

    public Teams() {
        super(EncryptedString.of("Teams").toString(), EncryptedString.of("Adds team checks for other features.").toString(), -1, Category.CLIENT);
    }

    public boolean isOnSameTeam(Entity entity) {
        if (!(entity instanceof PlayerEntity) || !this.isEnabled()) {
            return false;
        }

        PlayerEntity player = (PlayerEntity) entity;

        if (colorCheck.getValue()) {
            String playerName = player.getDisplayName().getString();
            String selfName = mc.player.getDisplayName().getString();
            if (playerName.startsWith("§") && selfName.startsWith("§")) {
                return playerName.charAt(1) == selfName.charAt(1);
            }
        }

        if (nameCheck.getValue()) {
            String playerName = player.getDisplayName().getString();
            String selfName = mc.player.getDisplayName().getString();
            int bracketIndex = playerName.lastIndexOf('[');
            if (bracketIndex != -1) {
                String playerTeam = playerName.substring(bracketIndex);
                return selfName.endsWith(playerTeam);
            }
        }

        if (scoreboardCheck.getValue()) {
            Team playerTeam = mc.world.getScoreboard().getScoreHolderTeam(player.getName().getString());
            Team selfTeam = mc.world.getScoreboard().getScoreHolderTeam(mc.player.getName().getString());
            return playerTeam != null && playerTeam.equals(selfTeam);
        }

        return false;
    }
}

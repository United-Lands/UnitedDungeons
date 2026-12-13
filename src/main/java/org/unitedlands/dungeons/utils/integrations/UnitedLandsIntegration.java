package org.unitedlands.dungeons.utils.integrations;

import java.util.ArrayList;
import java.util.UUID;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.unitedlands.annotations.UnitedListener;
import org.unitedlands.dungeons.UnitedDungeons;
import org.unitedlands.dungeons.classes.configs.UnitedDungeonsConfig;
import org.unitedlands.dungeons.managers.DungeonManager;
import org.unitedlands.unitedlands.classes.events.infoscreen.SettlementInfoScreenEvent;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementMapRenderEvent;
import org.unitedlands.unitedlands.classes.infoscreen.InfoScreenComponent;
import org.unitedlands.unitedlands.classes.metadata.StringMetaDataField;
import org.unitedlands.utils.United;

@UnitedListener(
    requirePlugins = { "UnitedLands" }
)
public class UnitedLandsIntegration implements Listener {

    private final String META_KEYNAME = "uniteddungeons_dungeon";

    @EventHandler(priority = EventPriority.HIGH)
    private void onSettlementScreen(SettlementInfoScreenEvent event) {

        if (!event.getSettlement().hasMetadata(META_KEYNAME))
            return;

        if (!UnitedDungeonsConfig.get().townScreen().enabled())
            return;

        var dungeonId = UUID
                .fromString(((StringMetaDataField) event.getSettlement().getMetadata(META_KEYNAME)).getValue());
        var dungeon = DungeonManager.instance().getDungeon(dungeonId);
        if (dungeon == null)
            return;

        var screen = event.getInfoScreen();
        var keys = new ArrayList<>(screen.getComponents().stream().map(InfoScreenComponent::getId).toList());
        for (var key : keys) {
            if (!key.equals("header") && !key.equals("footer"))
                screen.removeComponent(key);
        }

        screen.addComponent("header", "info-screens.settlement.header", UnitedDungeons.instance());
        screen.addComponent("name", "info-screens.settlement.name", UnitedDungeons.instance(), dungeon.getCleanName());
        screen.addComponent("description", "info-screens.settlement.description", UnitedDungeons.instance(), dungeon.getDescription());

        var plugin = UnitedDungeons.instance();
        String status = United.messenger().get("dungeon.state.open", plugin);
        if (!dungeon.isActive()) {
            status = United.messenger().get("dungeon.state.closed", plugin);
        } else if (dungeon.isLocked()) {
            status = United.messenger().get("dungeon.state.locked", plugin,
                    United.formatter().formatDuration(dungeon.getRemainingLockTime()));
        } else if (dungeon.isOnCooldown()) {
            status = United.messenger().get("dungeon.state.on-cooldown", plugin,
                    United.formatter().formatDuration(dungeon.getRemainingCooldown()));
        }

        screen.addComponent("status", "info-screens.settlement.status", UnitedDungeons.instance(), status);
    }

    @EventHandler(priority = EventPriority.HIGH)
    private void onSettlementMapRender(SettlementMapRenderEvent event) {

    }

}

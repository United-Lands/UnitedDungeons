package org.unitedlands.dungeons.utils.integrations;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.UUID;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerLoadEvent;
import org.unitedlands.annotations.UnitedListener;
import org.unitedlands.dungeons.UnitedDungeons;
import org.unitedlands.dungeons.classes.Dungeon;
import org.unitedlands.dungeons.classes.configs.UnitedDungeonsConfig;
import org.unitedlands.dungeons.events.DungeonCompleteEvent;
import org.unitedlands.dungeons.events.DungeonOpenEvent;
import org.unitedlands.dungeons.events.DungeonRemovedEvent;
import org.unitedlands.dungeons.events.DungeonUpdatedEvent;
import org.unitedlands.dungeons.managers.DungeonManager;
import org.unitedlands.unitedlands.classes.Settlement;
import org.unitedlands.unitedlands.classes.events.infoscreen.SettlementInfoScreenEvent;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementMapRenderEvent;
import org.unitedlands.unitedlands.classes.infoscreen.InfoScreenComponent;
import org.unitedlands.unitedlands.classes.metadata.StringMetaDataField;
import org.unitedlands.unitedlands.managers.IntegrationManager;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.utils.ColorUtils;
import org.unitedlands.utils.United;

@UnitedListener(
    requirePlugins = { "UnitedLands" }
)
public class UnitedLandsIntegration implements Listener {

    public static final String META_KEYNAME = "uniteddungeons_dungeon";

    @EventHandler(priority = EventPriority.HIGH)
    private void onSettlementScreen(SettlementInfoScreenEvent event) {

        if (!UnitedDungeonsConfig.get().townScreen().enabled())
            return;

        var dungeon = getLinkedDungeon(event.getSettlement());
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
        } else if (dungeon.getSession().isLocked()) {
            status = United.messenger().get("dungeon.state.locked", plugin,
                    United.formatter().formatDuration(dungeon.getSession().getRemainingLockTime()));
        } else if (dungeon.isOnCooldown()) {
            status = United.messenger().get("dungeon.state.on-cooldown", plugin,
                    United.formatter().formatDuration(dungeon.getRemainingCooldown()));
        }

        screen.addComponent("status", "info-screens.settlement.status", UnitedDungeons.instance(), status);
    }

    @EventHandler(priority = EventPriority.HIGH)
    private void onSettlementMapRender(SettlementMapRenderEvent event) {

        var settings = UnitedDungeonsConfig.get().map();
        if (!settings.enabled())
            return;

        var dungeon = getLinkedDungeon(event.getSettlement());
        if (dungeon == null)
            return;

        String status = settings.statusOpen();
        if (!dungeon.isActive()) {
            status = settings.statusClosed();
        } else if (dungeon.getSession().isLocked()) {
            status = settings.statusLocked().replace("{end}", formatEndTime(dungeon.getSession().getLockEndTime()));
        } else if (dungeon.isOnCooldown()) {
            status = settings.statusOnCooldown().replace("{end}", formatEndTime(dungeon.getCooldownEndTime()));
        }

        var infoBox = settings.infoBox()
                .replace("{dungeon-id}", dungeon.getUuid().toString())
                .replace("{dungeon-name}", ColorUtils.escapeHtml(dungeon.getCleanName()))
                .replace("{dungeon-description}", ColorUtils.escapeHtml(dungeon.getDescription()))
                .replace("{dungeon-status}", status);

        event.setName(dungeon.getCleanName());
        event.setInfoBox(infoBox);
        event.setFillColor(ColorUtils.hexToColor(settings.fillColor()).getRGB());
        event.setStrokeColor(ColorUtils.hexToColor(settings.strokeColor()).getRGB());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    private void onServerLoad(ServerLoadEvent event) {
        refreshDungeonSettlementMarkers();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    private void onDungeonOpen(DungeonOpenEvent event) {
        refreshSettlementMarkers(event.getDungeon());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    private void onDungeonComplete(DungeonCompleteEvent event) {
        refreshSettlementMarkers(event.getDungeon());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    private void onDungeonUpdated(DungeonUpdatedEvent event) {
        refreshSettlementMarkers(event.getDungeon());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    private void onDungeonRemoved(DungeonRemovedEvent event) {
        refreshSettlementMarkers(event.getDungeon());
    }

    public static void refreshSettlementMarker(Settlement settlement) {
        var integrationManager = IntegrationManager.instance();
        if (integrationManager == null || integrationManager.getMapRenderer() == null)
            return;
        integrationManager.getMapRenderer().addToRenderQueue(settlement);
    }

    private void refreshSettlementMarkers(Dungeon dungeon) {
        if (!UnitedDungeonsConfig.get().map().enabled())
            return;
        var dataManager = UnitedLandsDataManager.instance();
        if (dataManager == null || dataManager.getSettlements() == null)
            return;
        for (var settlement : dataManager.getSettlements()) {
            var linkedId = getLinkedDungeonId(settlement);
            if (linkedId != null && linkedId.equals(dungeon.getUuid()))
                refreshSettlementMarker(settlement);
        }
    }

    private void refreshDungeonSettlementMarkers() {
        if (!UnitedDungeonsConfig.get().map().enabled())
            return;
        var dataManager = UnitedLandsDataManager.instance();
        if (dataManager == null || dataManager.getSettlements() == null)
            return;
        for (var settlement : dataManager.getSettlements()) {
            if (getLinkedDungeonId(settlement) != null)
                refreshSettlementMarker(settlement);
        }
    }

    private String formatEndTime(long endTime) {
        var pattern = UnitedDungeonsConfig.get().map().timeFormat();
        DateTimeFormatter formatter;
        try {
            formatter = DateTimeFormatter.ofPattern(pattern);
        } catch (IllegalArgumentException ex) {
            United.logger().error("Invalid map time format '" + pattern + "': " + ex.getMessage());
            formatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
        }
        return formatter.format(Instant.ofEpochMilli(endTime).atZone(ZoneId.systemDefault()));
    }

    private UUID getLinkedDungeonId(Settlement settlement) {
        if (!settlement.hasMetadata(META_KEYNAME))
            return null;
        if (!(settlement.getMetadata(META_KEYNAME) instanceof StringMetaDataField field))
            return null;
        try {
            return UUID.fromString(field.getValue());
        } catch (IllegalArgumentException | NullPointerException ex) {
            return null;
        }
    }

    private Dungeon getLinkedDungeon(Settlement settlement) {
        var dungeonId = getLinkedDungeonId(settlement);
        if (dungeonId == null)
            return null;
        return DungeonManager.instance().getDungeon(dungeonId);
    }

}

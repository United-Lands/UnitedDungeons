package org.unitedlands.dungeons.listeners;

import org.bukkit.entity.LivingEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.jetbrains.annotations.NotNull;
import org.unitedlands.annotations.UnitedListener;
import org.unitedlands.dungeons.managers.MobManager;

@UnitedListener
public class MobDeathListener implements Listener {

    @EventHandler
    public void onMobDeath(EntityDeathEvent event) {
        handleMobDeath(event.getEntity());
    }

    @EventHandler
    public void onMobExplode(EntityExplodeEvent event) {
        if (event.getEntity() instanceof LivingEntity)
            handleMobDeath((LivingEntity) event.getEntity());
    }

    private void handleMobDeath(@NotNull LivingEntity entity) {
        MobManager.instance().checkMobKill(entity.getUniqueId());
    }
}
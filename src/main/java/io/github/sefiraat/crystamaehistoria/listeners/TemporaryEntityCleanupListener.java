package io.github.sefiraat.crystamaehistoria.listeners;

import io.github.sefiraat.crystamaehistoria.CrystamaeHistoria;
import io.github.sefiraat.crystamaehistoria.SpellMemory;
import io.github.sefiraat.crystamaehistoria.utils.Keys;
import io.github.sefiraat.crystamaehistoria.utils.datatypes.DataTypeMethods;
import io.github.sefiraat.crystamaehistoria.utils.datatypes.PersistentUUIDDataType;
import io.github.thebusybiscuit.slimefun4.libraries.dough.data.persistent.PersistentDataAPI;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.EntitiesLoadEvent;

/**
 * 清除区块卸载期间过期、或服务器重启/崩溃后残留的法术临时实体
 * （召唤物、魔法投射物、魔法下落方块）。这些实体只登记在内存表里，
 * 区块卸载时 Bukkit.getEntity 找不到它们，到期回收会漏掉，从而永久留在世界里。
 */
public class TemporaryEntityCleanupListener implements Listener {

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEntitiesLoad(EntitiesLoadEvent event) {
        final SpellMemory memory = CrystamaeHistoria.getSpellMemory();
        for (Entity entity : event.getEntities()) {
            if (entity instanceof Mob
                && DataTypeMethods.hasCustom(entity, Keys.PDC_IS_SPAWN_OWNER, PersistentUUIDDataType.TYPE)
            ) {
                if (!memory.isActiveSummon(entity.getUniqueId())) {
                    entity.remove();
                }
            } else if (PersistentDataAPI.getBoolean(entity, Keys.PDC_IS_MAGIC_TEMPORARY)
                && memory.findProjectile(entity.getUniqueId()) == null
                && memory.findFallingBlock(entity.getUniqueId()) == null
            ) {
                entity.remove();
            }
        }
    }
}

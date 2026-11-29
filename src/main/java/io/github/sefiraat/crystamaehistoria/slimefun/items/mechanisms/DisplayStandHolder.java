package io.github.sefiraat.crystamaehistoria.slimefun.items.mechanisms;

import io.github.sefiraat.crystamaehistoria.utils.ArmourStandUtils;
import me.mrCookieSlime.Slimefun.api.BlockStorage;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.UUID;

public abstract class DisplayStandHolder extends AbstractCache {

    protected DisplayStandHolder(BlockMenu blockMenu) {
        super(blockMenu);
    }

    @Override
    public void kill(Location location) {
        // 必须在 super.kill 清掉 BlockStorage 之前取盔甲架 UUID；
        // 否则 getDisplayStand() 找不到 ch_display_stand，会新生成一个再删掉，原盔甲架永久残留（#125）
        final String uuidString = BlockStorage.getLocationInfo(location, "ch_display_stand");
        if (uuidString != null) {
            try {
                final Entity stand = Bukkit.getEntity(UUID.fromString(uuidString));
                if (stand != null) {
                    stand.remove();
                }
            } catch (IllegalArgumentException ignored) {
                // UUID 格式损坏，忽略
            }
        }
        super.kill(location);
    }

    protected World getWorld() {
        return blockMenu.getLocation().getWorld();
    }

    protected Location getLocation() {
        return blockMenu.getLocation().clone();
    }

    protected Location getLocation(boolean centered) {
        if (centered) {
            return getLocation().add(0.5, 0.5, 0.5);
        } else {
            return getLocation();
        }
    }

    @ParametersAreNonnullByDefault
    protected ArmorStand getDisplayStand() {
        Block block = blockMenu.getBlock();
        String uuidString = BlockStorage.getLocationInfo(getLocation(), "ch_display_stand");
        if (uuidString != null) {
            UUID uuid = UUID.fromString(uuidString);
            return (ArmorStand) Bukkit.getEntity(uuid);
        } else {
            final ArmorStand armorStand = (ArmorStand) block.getWorld().spawnEntity(getLocation().add(0.5, -1.7, 0.5), EntityType.ARMOR_STAND);
            ArmourStandUtils.setDisplay(armorStand);
            BlockStorage.addBlockInfo(block.getLocation(), "ch_display_stand", armorStand.getUniqueId().toString());
            return armorStand;
        }
    }

}

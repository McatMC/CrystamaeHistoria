package io.github.sefiraat.crystamaehistoria;

import io.github.sefiraat.crystamaehistoria.magic.CastInformation;
import io.github.sefiraat.crystamaehistoria.magic.DisplayItem;
import io.github.sefiraat.crystamaehistoria.magic.spells.spellobjects.MagicFallingBlock;
import io.github.sefiraat.crystamaehistoria.magic.spells.spellobjects.MagicProjectile;
import io.github.sefiraat.crystamaehistoria.magic.spells.spellobjects.MagicSummon;
import io.github.sefiraat.crystamaehistoria.runnables.spells.SpellTickRunnable;
import io.github.thebusybiscuit.slimefun4.libraries.dough.blocks.BlockPosition;
import io.github.thebusybiscuit.slimefun4.libraries.dough.collections.Pair;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.util.BoundingBox;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class SpellMemory {

    @Getter
    private final Map<MagicProjectile, Pair<CastInformation, Long>> projectileMap = new HashMap<>();
    @Getter
    private final Map<MagicFallingBlock, Pair<CastInformation, Long>> fallingBlockMap = new HashMap<>();
    // 以实体 UUID 为键的索引，命中事件 O(1) 查找（原先对整张表 stream().filter，O(n²)）
    private final Map<UUID, MagicProjectile> projectileIndex = new HashMap<>();
    private final Map<UUID, MagicFallingBlock> fallingBlockIndex = new HashMap<>();
    @Getter
    private final Map<UUID, Pair<CastInformation, Long>> strikeMap = new HashMap<>();
    @Getter
    private final Map<SpellTickRunnable, Integer> tickingCastables = new HashMap<>();
    @Getter
    private final Map<BlockPosition, Long> blocksToRemove = new HashMap<>();
    @Getter
    private final Map<MagicSummon, Long> summonedEntities = new HashMap<>();
    @Getter
    private final Map<UUID, Long> playersWithFlight = new HashMap<>();
    @Getter
    private final Map<UUID, Long> playersWithFrozenTime = new HashMap<>();
    @Getter
    private final Map<UUID, Long> playersWithFrozenWeather = new HashMap<>();
    @Getter
    private final Map<UUID, Long> inhibitedEndermen = new HashMap<>();
    @Getter
    private final Map<BoundingBox, Long> noSpawningAreas = new HashMap<>();
    @Getter
    private final Map<DisplayItem, Long> displayItems = new HashMap<>();
    @Getter
    private final Map<UUID, Location> sleepingBags = new HashMap<>();

    public void clearAll() {
        // Cancels all outstanding spells being cast
        for (SpellTickRunnable spellTickRunnable : tickingCastables.keySet()) {
            spellTickRunnable.cancel();
        }
        tickingCastables.clear();

        // Clear all projectiles created from spells
        removeProjectiles(true);
        projectileMap.clear();
        projectileIndex.clear();

        // Clear all projectiles created from spells
        removeFallingBlocks(true);
        fallingBlockMap.clear();
        fallingBlockIndex.clear();

        // Clear all spawned entities created from spells
        removeEntities(true);
        summonedEntities.clear();

        // Remove all temporary blocks
        removeBlocks(true);
        blocksToRemove.clear();

        // Remove and disable all players flight
        removeFlight(true);
        playersWithFlight.clear();

        // Reset all players personal time
        removeFrozenTime(true);
        playersWithFrozenTime.clear();

        // Reset all players personal weather
        removeFrozenWeather(true);
        playersWithFrozenWeather.clear();

        // Reenable Enderman teleporting
        removeEnderman(true);
        inhibitedEndermen.clear();

        // Re-enable Chunk Spawning
        enableSpawningInArea(true);
        noSpawningAreas.clear();

        // Remove Floating display items
        removeDisplayItems(true);
        displayItems.clear();

        // Remove Sleeping Bags
        removeSleepingBags();
        sleepingBags.clear();

    }

    public void addProjectile(MagicProjectile magicProjectile, Pair<CastInformation, Long> value) {
        projectileMap.put(magicProjectile, value);
        projectileIndex.put(magicProjectile.getProjectileUUID(), magicProjectile);
    }

    public void forgetProjectile(MagicProjectile magicProjectile) {
        projectileMap.remove(magicProjectile);
        projectileIndex.remove(magicProjectile.getProjectileUUID());
    }

    public boolean isActiveSummon(UUID entityUuid) {
        final long now = System.currentTimeMillis();
        for (Map.Entry<MagicSummon, Long> entry : summonedEntities.entrySet()) {
            if (entry.getKey().getMobUUID().equals(entityUuid)) {
                return entry.getValue() >= now;
            }
        }
        return false;
    }

    @Nullable
    public MagicProjectile findProjectile(UUID entityUuid) {
        return projectileIndex.get(entityUuid);
    }

    public void addFallingBlock(MagicFallingBlock magicFallingBlock, Pair<CastInformation, Long> value) {
        fallingBlockMap.put(magicFallingBlock, value);
        fallingBlockIndex.put(magicFallingBlock.getFallingBlockUUID(), magicFallingBlock);
    }

    public void forgetFallingBlock(MagicFallingBlock magicFallingBlock) {
        fallingBlockMap.remove(magicFallingBlock);
        fallingBlockIndex.remove(magicFallingBlock.getFallingBlockUUID());
    }

    @Nullable
    public MagicFallingBlock findFallingBlock(UUID entityUuid) {
        return fallingBlockIndex.get(entityUuid);
    }

    public void removeProjectiles(boolean forceRemoveAll) {
        // 过期时实体若在未加载区块里，kill() 找不到实体只能删表项；
        // 残留实体带 PDC_IS_MAGIC_TEMPORARY 标记，由 TemporaryEntityCleanupListener 在区块重新加载时清除
        Set<MagicProjectile> set = new HashSet<>(projectileMap.keySet());
        for (MagicProjectile magicProjectile : set) {
            long expiry = projectileMap.get(magicProjectile).getSecondValue();
            if (System.currentTimeMillis() > expiry || forceRemoveAll) {
                magicProjectile.kill();
            }
        }
    }

    public void removeFallingBlocks(boolean forceRemoveAll) {
        Set<MagicFallingBlock> set = new HashSet<>(fallingBlockMap.keySet());
        for (MagicFallingBlock magicFallingBlock : set) {
            long expiry = fallingBlockMap.get(magicFallingBlock).getSecondValue();
            if (System.currentTimeMillis() > expiry || forceRemoveAll) {
                magicFallingBlock.kill();
            }
        }
    }

    public void removeEntities(boolean forceRemoveAll) {
        Set<MagicSummon> set = new HashSet<>(CrystamaeHistoria.getSummonedEntityMap().keySet());
        for (MagicSummon magicSummon : set) {
            long expiry = summonedEntities.get(magicSummon);
            if (System.currentTimeMillis() > expiry || forceRemoveAll) {
                magicSummon.kill();
            } else if (magicSummon.getMob() != null) {
                magicSummon.run();
            }
            // 未过期但找不到实体（区块已卸载或已死亡）：保留表项直到过期，
            // 过期后残留实体由 TemporaryEntityCleanupListener 在区块加载时清除
        }
    }

    public void removeBlocks(boolean forceRemoveAll) {
        long time = System.currentTimeMillis();
        final Set<Map.Entry<BlockPosition, Long>> set = new HashSet<>(blocksToRemove.entrySet());
        for (Map.Entry<BlockPosition, Long> entry : set) {
            if (forceRemoveAll || entry.getValue() < time) {
                entry.getKey().getBlock().setType(Material.AIR);
                blocksToRemove.remove(entry.getKey());
            }
        }
    }

    public void removeFlight(boolean forceRemoveAll) {
        long time = System.currentTimeMillis();
        final Set<Map.Entry<UUID, Long>> set = new HashSet<>(playersWithFlight.entrySet());
        for (Map.Entry<UUID, Long> entry : set) {
            if (forceRemoveAll || entry.getValue() < time) {
                Player player = Bukkit.getPlayer(entry.getKey());
                if (player != null) {
                    player.setAllowFlight(false);
                    player.setFlying(false);
                    playersWithFlight.remove(entry.getKey());
                }
            }
        }
    }

    public void removeFrozenTime(boolean forceRemoveAll) {
        long time = System.currentTimeMillis();
        final Set<Map.Entry<UUID, Long>> set = new HashSet<>(playersWithFrozenTime.entrySet());
        for (Map.Entry<UUID, Long> entry : set) {
            if (forceRemoveAll || entry.getValue() < time) {
                Player player = Bukkit.getPlayer(entry.getKey());
                if (player != null) {
                    player.resetPlayerTime();
                    playersWithFrozenTime.remove(entry.getKey());
                }
            }
        }
    }

    public void removeFrozenWeather(boolean forceRemoveAll) {
        long time = System.currentTimeMillis();
        final Set<Map.Entry<UUID, Long>> set = new HashSet<>(playersWithFrozenWeather.entrySet());
        for (Map.Entry<UUID, Long> entry : set) {
            if (forceRemoveAll || entry.getValue() < time) {
                Player player = Bukkit.getPlayer(entry.getKey());
                if (player != null) {
                    player.resetPlayerWeather();
                    playersWithFrozenWeather.remove(entry.getKey());
                }
            }
        }
    }

    public void removeEnderman(boolean forceRemoveAll) {
        long time = System.currentTimeMillis();
        final Set<Map.Entry<UUID, Long>> set = new HashSet<>(inhibitedEndermen.entrySet());
        for (Map.Entry<UUID, Long> entry : set) {
            if (forceRemoveAll || entry.getValue() < time) {
                inhibitedEndermen.remove(entry.getKey());
            }
        }
    }

    public void enableSpawningInArea(boolean forceRemoveAll) {
        long time = System.currentTimeMillis();
        final Set<Map.Entry<BoundingBox, Long>> set = new HashSet<>(noSpawningAreas.entrySet());
        for (Map.Entry<BoundingBox, Long> entry : set) {
            if (forceRemoveAll || entry.getValue() < time) {
                noSpawningAreas.remove(entry.getKey());
            }
        }
    }

    public void removeDisplayItems(boolean forceRemoveAll) {
        long time = System.currentTimeMillis();
        final Set<Map.Entry<DisplayItem, Long>> set = new HashSet<>(displayItems.entrySet());
        for (Map.Entry<DisplayItem, Long> entry : set) {
            if (forceRemoveAll || entry.getValue() < time) {
                entry.getKey().kill();
                displayItems.remove(entry.getKey());
            }
        }
    }

    public void removeSleepingBags() {
        final Set<Map.Entry<UUID, Location>> set = new HashSet<>(sleepingBags.entrySet());
        for (Map.Entry<UUID, Location> entry : set) {
            final Block block = entry.getValue().getBlock();
            block.setType(Material.AIR);
        }
    }

    public void removeFlight(Player player) {
        if (playersWithFlight.containsKey(player.getUniqueId())) {
            player.setAllowFlight(false);
            player.setFlying(false);
            playersWithFlight.remove(player.getUniqueId());
        }
    }

    public void stopBlockRemoval(Block block) {
        BlockPosition blockPosition = new BlockPosition(block);
        blocksToRemove.remove(blockPosition);
    }
}

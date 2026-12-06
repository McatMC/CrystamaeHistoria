package io.github.sefiraat.crystamaehistoria.slimefun.items.artistic;

import io.github.sefiraat.crystamaehistoria.CrystamaeHistoria;
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.ShulkerBox;
import org.bukkit.block.data.Directional;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.MockedStatic;

import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MagicPaintbrushTest {
    private static MockedStatic<Bukkit> bukkit;
    private static MockedStatic<Slimefun> slimefun;
    private static MockedStatic<CrystamaeHistoria> crystamae;
    private final MagicPaintbrush brush = new MagicPaintbrush() {};

    @BeforeAll
    static void prepareTags() {
        bukkit = mockStatic(Bukkit.class);
        bukkit.when(() -> Bukkit.getTag(anyString(), any(NamespacedKey.class), any(Class.class)))
            .thenAnswer(call -> {
                String key = ((NamespacedKey) call.getArgument(1)).getKey();
                Tag<Material> tag = mock(Tag.class);
                when(tag.isTagged(any(Material.class))).thenAnswer(check -> {
                    Material material = check.getArgument(0);
                    return (key.equals("shulker_boxes") && material.name().endsWith("SHULKER_BOX"))
                        || (key.equals("wool") && material.name().endsWith("_WOOL"));
                });
                return tag;
            });
        Slimefun sf = mock(Slimefun.class);
        when(sf.getName()).thenReturn("Slimefun");
        slimefun = mockStatic(Slimefun.class);
        slimefun.when(Slimefun::instance).thenReturn(sf);
        CrystamaeHistoria plugin = mock(CrystamaeHistoria.class);
        when(plugin.getName()).thenReturn("CrystamaeHistoria");
        when(plugin.getLogger()).thenReturn(Logger.getLogger("paintbrush-test"));
        crystamae = mockStatic(CrystamaeHistoria.class);
        crystamae.when(CrystamaeHistoria::getInstance).thenReturn(plugin);
    }

    @AfterAll
    static void closeTags() {
        crystamae.close();
        slimefun.close();
        bukkit.close();
    }

    @ParameterizedTest
    @EnumSource(value = BlockFace.class, names = {"NORTH", "EAST", "SOUTH", "WEST", "UP", "DOWN"})
    void recolorUpdatesTheOriginalTileSnapshotAndKeepsEveryFacing(BlockFace facing) {
        Block block = mock(Block.class);
        ShulkerBox state = mock(ShulkerBox.class);
        Directional original = mock(Directional.class);
        Directional painted = mock(Directional.class);
        when(block.getType()).thenReturn(Material.WHITE_SHULKER_BOX);
        when(block.getState()).thenReturn(state);
        when(state.getBlockData()).thenReturn(original);
        when(original.getFacing()).thenReturn(facing);
        when(state.update(true, false)).thenReturn(true);
        bukkit.when(() -> Bukkit.createBlockData(Material.RED_SHULKER_BOX)).thenReturn(painted);

        assertTrue(brush.tryPaintBlock(PaintProfile.RED, block));

        verify(painted).setFacing(facing);
        verify(state).setBlockData(painted);
        verify(state).update(true, false);
        // The original snapshot owns all TileState data; a blank replacement cannot retain it.
        verify(block, never()).setType(any(Material.class));
        verify(block, never()).setType(any(Material.class), anyBoolean());
    }

    @Test
    void unchangedColorDoesNotUpdateOrConsumeAUse() {
        Block block = mock(Block.class);
        when(block.getType()).thenReturn(Material.RED_SHULKER_BOX);
        assertFalse(brush.tryPaintBlock(PaintProfile.RED, block));
        verify(block, never()).getState();
        verify(block, never()).setType(any(Material.class));
    }

    @Test
    void unsuccessfulSnapshotUpdateDoesNotConsumeAUse() {
        Block block = mock(Block.class);
        ShulkerBox state = mock(ShulkerBox.class);
        Directional original = mock(Directional.class);
        Directional painted = mock(Directional.class);
        when(block.getType()).thenReturn(Material.WHITE_SHULKER_BOX);
        when(block.getState()).thenReturn(state);
        when(state.getBlockData()).thenReturn(original);
        when(original.getFacing()).thenReturn(BlockFace.EAST);
        when(state.update(true, false)).thenReturn(false);
        bukkit.when(() -> Bukkit.createBlockData(Material.RED_SHULKER_BOX)).thenReturn(painted);
        assertFalse(brush.tryPaintBlock(PaintProfile.RED, block));
    }

    @Test
    void ordinaryWoolKeepsItsExistingRecolorPath() {
        Block block = mock(Block.class);
        when(block.getType()).thenReturn(Material.WHITE_WOOL);
        assertTrue(brush.tryPaintBlock(PaintProfile.RED, block));
        verify(block).setType(Material.RED_WOOL);
        verify(block, never()).getState();
    }
}

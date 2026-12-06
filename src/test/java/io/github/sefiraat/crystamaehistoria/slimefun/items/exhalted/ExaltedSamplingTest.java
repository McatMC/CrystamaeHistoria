package io.github.sefiraat.crystamaehistoria.slimefun.items.exhalted;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ExaltedSamplingTest {
    @ParameterizedTest
    @ValueSource(ints = {4, 9})
    void everyHarvestSampleUsesTheSameOriginalPlane(int range) throws Exception {
        ExaltedHarvester harvester = mock(ExaltedHarvester.class, CALLS_REAL_METHODS);
        Field field = ExaltedHarvester.class.getDeclaredField("range");
        field.setAccessible(true);
        field.setInt(harvester, range);
        Fixture f = new Fixture();
        Ageable age = mock(Ageable.class);
        when(age.getAge()).thenReturn(7);
        when(age.getMaximumAge()).thenReturn(7);
        when(f.block.getBlockData()).thenReturn(age);
        when(f.block.getType()).thenReturn(Material.WHEAT);

        harvester.onExalt(harvester, f.origin);

        f.check(range, range);
        verify(f.block, times(range)).breakNaturally();
        verify(f.block, times(range)).setType(Material.WHEAT);
    }

    @Test
    void immatureCropsAreNotHarvested() throws Exception {
        ExaltedHarvester harvester = mock(ExaltedHarvester.class, CALLS_REAL_METHODS);
        Field field = ExaltedHarvester.class.getDeclaredField("range");
        field.setAccessible(true);
        field.setInt(harvester, 4);
        Fixture f = new Fixture();
        Ageable age = mock(Ageable.class);
        when(age.getAge()).thenReturn(6);
        when(age.getMaximumAge()).thenReturn(7);
        when(f.block.getBlockData()).thenReturn(age);
        when(f.block.getType()).thenReturn(Material.WHEAT);

        harvester.onExalt(harvester, f.origin);

        f.check(4, 4);
        verify(f.block, never()).breakNaturally();
        verify(f.block, never()).setType(any());
    }

    @Test
    void allFourSeaBreezeSamplesStayWithinFiveBlocksOfTheOriginalCenter() {
        ExaltedSeaBreeze breeze = mock(ExaltedSeaBreeze.class, CALLS_REAL_METHODS);
        Fixture f = new Fixture();
        when(f.block.getType()).thenReturn(Material.STONE);

        breeze.onExalt(breeze, f.origin);

        f.check(4, 5);
        verify(f.block, never()).setType(any());
    }

    private static class Fixture {
        final World world = mock(World.class);
        final Block block = mock(Block.class);
        final Location origin = new Location(world, -15.5, 65.5, 32.5);
        final Location original = origin.clone();
        final List<int[]> samples = new ArrayList<>();

        Fixture() {
            when(world.getBlockAt(any(Location.class))).thenAnswer(call -> {
                Location sample = call.getArgument(0);
                samples.add(new int[]{sample.getBlockX(), sample.getBlockY(), sample.getBlockZ()});
                return block;
            });
        }

        void check(int count, int radius) {
            assertEquals(original, origin, "The caller's display location must not be mutated");
            assertEquals(count, samples.size());
            for (int[] sample : samples) {
                assertEquals(64, sample[1], "Every sample must be at display Y - 1.5");
                assertTrue(sample[0] >= -16 - radius && sample[0] <= -16 + radius);
                assertTrue(sample[2] >= 32 - radius && sample[2] <= 32 + radius);
            }
        }
    }
}

package io.github.sefiraat.crystamaehistoria.slimefun.items.gadgets;

import io.github.sefiraat.crystamaehistoria.utils.GeneralUtils;
import io.github.sefiraat.crystamaehistoria.utils.ParticleUtils;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedStatic;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class GreenHouseGlassTest {
    @ParameterizedTest
    @CsvSource({"5,NORMAL,6000,true", "10,NORMAL,6000,true", "20,NORMAL,6000,true",
        "5,NORMAL,18000,false", "10,NORMAL,18000,false", "20,NORMAL,18000,false",
        "5,NORMAL,0,true", "5,NORMAL,12999,true", "5,NORMAL,13000,false",
        "5,NORMAL,23999,false", "5,NETHER,6000,false", "5,THE_END,6000,false"})
    void onlyOverworldDayCanGrow(int rate, World.Environment environment, long time, boolean grows) throws Exception {
        Fixture f = new Fixture(rate, environment, time);
        try (MockedStatic<GeneralUtils> chance = mockStatic(GeneralUtils.class);
             MockedStatic<ParticleUtils> particles = mockStatic(ParticleUtils.class)) {
            chance.when(() -> GeneralUtils.testChance(rate, 100)).thenReturn(true);
            f.tick();
            chance.verify(() -> GeneralUtils.testChance(rate, 100));
            verify(f.crop, grows ? times(1) : never()).setBlockData(f.age);
            verify(f.age, grows ? times(1) : never()).setAge(3);
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {5, 10, 20})
    void failedRollDoesNotScanOrGrow(int rate) throws Exception {
        Fixture f = new Fixture(rate, World.Environment.NORMAL, 6000);
        try (MockedStatic<GeneralUtils> chance = mockStatic(GeneralUtils.class)) {
            chance.when(() -> GeneralUtils.testChance(rate, 100)).thenReturn(false);
            f.tick();
            verify(f.world, never()).rayTrace(any(Location.class), any(Vector.class), anyDouble(),
                any(FluidCollisionMode.class), anyBoolean(), anyDouble(), any());
            verify(f.crop, never()).setBlockData(any());
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {5, 10, 20})
    void registeredRateMeansThatManySuccessfulRollsOutOfOneHundred(int rate) {
        try (MockedStatic<GeneralUtils> chance = mockStatic(GeneralUtils.class)) {
            chance.when(() -> GeneralUtils.testChance(rate, 100)).thenCallRealMethod();
            int successes = 0;
            for (int roll = 1; roll <= 100; roll++) {
                chance.when(() -> GeneralUtils.roll(100, true)).thenReturn(roll);
                if (GeneralUtils.testChance(rate, 100)) successes++;
            }
            assertEquals(rate, successes);
        }
    }

    @Test
    void matureCropIsNotWrittenAgain() throws Exception {
        Fixture f = new Fixture(20, World.Environment.NORMAL, 6000);
        when(f.age.getAge()).thenReturn(7);
        assertNoGrowth(f);
    }

    @Test
    void solidObstructionIsNotPassedThrough() throws Exception {
        Fixture f = new Fixture(20, World.Environment.NORMAL, 6000);
        when(f.crop.isSolid()).thenReturn(true);
        assertNoGrowth(f);
        verify(f.crop, never()).getBlockData();
    }

    @Test
    void missingRayTargetDoesNothing() throws Exception {
        Fixture f = new Fixture(20, World.Environment.NORMAL, 6000);
        when(f.world.rayTrace(any(Location.class), any(Vector.class), eq(30.0),
            eq(FluidCollisionMode.ALWAYS), eq(false), eq(0.1), isNull())).thenReturn(null);
        assertNoGrowth(f);
    }

    private void assertNoGrowth(Fixture f) {
        try (MockedStatic<GeneralUtils> chance = mockStatic(GeneralUtils.class)) {
            chance.when(() -> GeneralUtils.testChance(20, 100)).thenReturn(true);
            f.tick();
            verify(f.crop, never()).setBlockData(any());
        }
    }

    private static class Fixture {
        final GreenHouseGlass glass = mock(GreenHouseGlass.class, CALLS_REAL_METHODS);
        final World world = mock(World.class);
        final Block machine = mock(Block.class);
        final Block crop = mock(Block.class);
        final Ageable age = mock(Ageable.class);

        Fixture(int rate, World.Environment environment, long time) throws Exception {
            Field field = GreenHouseGlass.class.getDeclaredField("rate");
            field.setAccessible(true);
            field.setInt(glass, rate);
            when(world.getEnvironment()).thenReturn(environment);
            when(world.getTime()).thenReturn(time);
            when(machine.getWorld()).thenReturn(world);
            when(machine.getLocation()).thenAnswer(call -> new Location(world, 0, 70, 0));
            when(crop.getLocation()).thenAnswer(call -> new Location(world, 0, 64, 0));
            when(crop.getBlockData()).thenReturn(age);
            when(age.getAge()).thenReturn(2);
            when(age.getMaximumAge()).thenReturn(7);
            when(world.rayTrace(any(Location.class), any(Vector.class), eq(30.0),
                eq(FluidCollisionMode.ALWAYS), eq(false), eq(0.1), isNull()))
                .thenReturn(new RayTraceResult(new Vector(0, 64, 0), crop, org.bukkit.block.BlockFace.UP));
        }

        void tick() { glass.onTick(machine, null, null); }
    }
}

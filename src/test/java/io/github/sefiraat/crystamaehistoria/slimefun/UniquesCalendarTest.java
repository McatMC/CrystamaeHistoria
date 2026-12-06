package io.github.sefiraat.crystamaehistoria.slimefun;

import org.bukkit.entity.Player;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.MockedStatic;

import java.lang.reflect.Method;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class UniquesCalendarTest {
    @ParameterizedTest
    @CsvSource({"2026-12-20,false", "2026-12-21,true", "2026-12-31,true",
        "2027-01-01,true", "2027-01-04,true", "2027-01-05,false",
        "2027-07-01,false", "2028-01-04,true"})
    void christmasKeepsTheOriginalCrossYearWindow(String day, boolean allowed) throws Exception {
        assertDateGate("isChristmas", day, allowed);
    }

    @ParameterizedTest
    @CsvSource({"2023-03-08,false", "2023-03-09,true", "2023-03-21,true",
        "2023-03-22,false", "2026-03-09,false"})
    void anniversaryRemainsTheOneTime2023Event(String day, boolean allowed) throws Exception {
        assertDateGate("isTenthAnniversary", day, allowed);
    }

    private void assertDateGate(String name, String day, boolean allowed) throws Exception {
        LocalDate date = LocalDate.parse(day);
        Method method = Uniques.class.getDeclaredMethod(name, Player.class);
        method.setAccessible(true);
        try (MockedStatic<LocalDate> dates = mockStatic(LocalDate.class, CALLS_REAL_METHODS)) {
            dates.when(LocalDate::now).thenReturn(date);
            assertEquals(allowed, method.invoke(null, (Player) null));
        }
    }
}

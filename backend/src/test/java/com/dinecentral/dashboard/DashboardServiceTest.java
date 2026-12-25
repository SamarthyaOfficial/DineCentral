package com.dinecentral.dashboard;

import static org.assertj.core.api.Assertions.assertThat;

import com.dinecentral.dashboard.DashboardDto.DayPoint;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class DashboardServiceTest {

    @Test
    void quietDaysAreFilledInAsZeroSoTheChartHasNoGaps() {
        LocalDate first = LocalDate.parse("2026-03-01");
        List<DayPoint> found = List.of(
                new DayPoint(LocalDate.parse("2026-03-02"), 3, new BigDecimal("45.50")),
                new DayPoint(LocalDate.parse("2026-03-04"), 1, new BigDecimal("9.00")));

        List<DayPoint> all = DashboardService.fillMissingDays(first, 5, found);

        assertThat(all).extracting(DayPoint::date).containsExactly(
                LocalDate.parse("2026-03-01"), LocalDate.parse("2026-03-02"), LocalDate.parse("2026-03-03"),
                LocalDate.parse("2026-03-04"), LocalDate.parse("2026-03-05"));
        assertThat(all).extracting(DayPoint::orders).containsExactly(0L, 3L, 0L, 1L, 0L);
        assertThat(all.get(0).revenue()).isEqualByComparingTo("0");
    }

    @Test
    void averageOrderValueIsRoundedToCentsAndSafeWithNoOrders() {
        assertThat(DashboardService.average(new BigDecimal("100.00"), 3)).isEqualByComparingTo("33.33");
        assertThat(DashboardService.average(new BigDecimal("0"), 0)).isEqualByComparingTo("0");
    }
}

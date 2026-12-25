package com.dinecentral.dashboard;

import com.dinecentral.common.BadRequestException;
import com.dinecentral.dashboard.DashboardDto.DayPoint;
import com.dinecentral.dashboard.DashboardDto.Kpis;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {

    static final int MAX_DAYS = 90;

    private final DashboardRepository repo;
    private final Clock clock;

    public DashboardService(DashboardRepository repo, Clock clock) {
        this.repo = repo;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public DashboardDto dashboard(Long branchId, int days) {
        if (days < 1 || days > MAX_DAYS) {
            throw new BadRequestException("days must be between 1 and " + MAX_DAYS);
        }
        long branch = branchId == null ? 0 : branchId;
        Instant now = Instant.now(clock);
        LocalDate today = now.atZone(ZoneOffset.UTC).toLocalDate();
        LocalDate firstDay = today.minusDays(days - 1L);
        Instant from = firstDay.atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant to = today.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);

        List<DayPoint> daily = fillMissingDays(firstDay, days, repo.dailySales(branch, from, to));
        DayPoint todayPoint = daily.get(daily.size() - 1);
        long ordersInRange = daily.stream().mapToLong(DayPoint::orders).sum();
        BigDecimal revenueInRange = daily.stream().map(DayPoint::revenue).reduce(DashboardRepository.zero(), BigDecimal::add);

        Kpis kpis = new Kpis(todayPoint.orders(), todayPoint.revenue(), ordersInRange, revenueInRange,
                average(revenueInRange, ordersInRange), repo.activeOrders(branch, now.minus(Duration.ofHours(24))), repo.staffClockedIn(branch));
        return new DashboardDto(branchId, days, kpis, daily, repo.topDishes(branch, from, to, 5), repo.branchSales(from, to));
    }

    /** One entry per day for the whole range: quiet days appear as zero instead of leaving gaps in the chart. */
    static List<DayPoint> fillMissingDays(LocalDate firstDay, int days, List<DayPoint> found) {
        Map<LocalDate, DayPoint> byDate = found.stream().collect(Collectors.toMap(DayPoint::date, Function.identity()));
        List<DayPoint> all = new ArrayList<>(days);
        for (int i = 0; i < days; i++) {
            LocalDate d = firstDay.plusDays(i);
            all.add(byDate.getOrDefault(d, new DayPoint(d, 0, DashboardRepository.zero())));
        }
        return all;
    }

    static BigDecimal average(BigDecimal total, long count) {
        return count == 0 ? DashboardRepository.zero() : total.divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);
    }
}

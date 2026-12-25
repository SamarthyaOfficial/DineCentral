package com.dinecentral.dashboard;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Everything the manager dashboard shows, in one response. branchId is null for "all branches". */
public record DashboardDto(Long branchId, int days, Kpis kpis, List<DayPoint> daily, List<TopDish> topDishes, List<BranchSales> branches) {

    public record Kpis(long ordersToday, BigDecimal revenueToday, long ordersInRange, BigDecimal revenueInRange,
                       BigDecimal averageOrderValue, long activeOrders, long staffClockedIn) {
    }

    public record DayPoint(LocalDate date, long orders, BigDecimal revenue) {
    }

    public record TopDish(String name, long quantity, BigDecimal revenue) {
    }

    public record BranchSales(Long branchId, String name, long orders, BigDecimal revenue) {
    }
}

package com.dinecentral.dashboard;

import com.dinecentral.dashboard.DashboardDto.BranchSales;
import com.dinecentral.dashboard.DashboardDto.DayPoint;
import com.dinecentral.dashboard.DashboardDto.TopDish;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * The dashboard's numbers, straight from SQL aggregates (COUNT, SUM, GROUP BY). We use plain SQL
 * here because reports are "questions about many rows", which SQL answers in one query, far more
 * efficiently than loading every order into Java objects.
 *
 * What counts as a SALE: an order that has been paid (PAID, PREPARING, READY, OUT_FOR_DELIVERY or COMPLETED).
 * Unpaid and cancelled orders never count. branch = 0 means "all branches".
 */
@Repository
public class DashboardRepository {

    private static final String SOLD = "o.status IN ('PAID','PREPARING','READY','OUT_FOR_DELIVERY','COMPLETED') AND o.paid_at >= :from AND o.paid_at < :to"
            + " AND (:branch = 0 OR o.branch_id = :branch)";

    private final JdbcClient jdbc;

    public DashboardRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<DayPoint> dailySales(long branch, Instant from, Instant to) {
        return jdbc.sql("SELECT (o.paid_at AT TIME ZONE 'UTC')::date AS day, count(*) AS orders, coalesce(sum(o.total), 0) AS revenue "
                        + "FROM orders o WHERE " + SOLD + " GROUP BY 1 ORDER BY 1")
                .param("branch", branch).param("from", java.sql.Timestamp.from(from)).param("to", java.sql.Timestamp.from(to))
                .query((rs, n) -> new DayPoint(rs.getDate("day").toLocalDate(), rs.getLong("orders"), rs.getBigDecimal("revenue")))
                .list();
    }

    public List<TopDish> topDishes(long branch, Instant from, Instant to, int limit) {
        return jdbc.sql("SELECT oi.item_name AS name, sum(oi.quantity) AS qty, sum(oi.unit_price * oi.quantity) AS revenue "
                        + "FROM order_items oi JOIN orders o ON o.id = oi.order_id WHERE " + SOLD
                        + " GROUP BY oi.item_name ORDER BY qty DESC, revenue DESC, name LIMIT :limit")
                .param("branch", branch).param("from", java.sql.Timestamp.from(from)).param("to", java.sql.Timestamp.from(to)).param("limit", limit)
                .query((rs, n) -> new TopDish(rs.getString("name"), rs.getLong("qty"), rs.getBigDecimal("revenue")))
                .list();
    }

    /** Every branch, even one with no sales (LEFT JOIN), so the comparison always lists them all. */
    public List<BranchSales> branchSales(Instant from, Instant to) {
        return jdbc.sql("SELECT b.id, b.name, count(o.id) AS orders, coalesce(sum(o.total), 0) AS revenue FROM branches b "
                        + "LEFT JOIN orders o ON o.branch_id = b.id AND o.status IN ('PAID','PREPARING','READY','OUT_FOR_DELIVERY','COMPLETED') "
                        + "AND o.paid_at >= :from AND o.paid_at < :to GROUP BY b.id, b.name ORDER BY b.name")
                .param("from", java.sql.Timestamp.from(from)).param("to", java.sql.Timestamp.from(to))
                .query((rs, n) -> new BranchSales(rs.getLong("id"), rs.getString("name"), rs.getLong("orders"), rs.getBigDecimal("revenue")))
                .list();
    }

    /** Orders in the kitchen right now (paid but not yet handed over), within the kitchen's 24 h window. */
    public long activeOrders(long branch, Instant since) {
        return jdbc.sql("SELECT count(*) FROM orders o WHERE o.status IN ('PAID','PREPARING','READY') AND o.paid_at >= :since AND (:branch = 0 OR o.branch_id = :branch)")
                .param("branch", branch).param("since", java.sql.Timestamp.from(since)).query(Long.class).single();
    }

    public long staffClockedIn(long branch) {
        return jdbc.sql("SELECT count(*) FROM attendance a WHERE a.clock_out IS NULL AND (:branch = 0 OR a.branch_id = :branch)")
                .param("branch", branch).query(Long.class).single();
    }

    static BigDecimal zero() {
        return BigDecimal.ZERO.setScale(2);
    }

}

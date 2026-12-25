package com.dinecentral.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.dinecentral.branch.Branch;
import com.dinecentral.branch.BranchRepository;
import com.dinecentral.common.BusinessRuleException;
import com.dinecentral.common.NotFoundException;
import com.dinecentral.menu.MenuItem;
import com.dinecentral.menu.MenuItemRepository;
import com.dinecentral.payment.PaymentGateway;
import com.dinecentral.user.UserRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.BeanUtils;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

/** Unit tests for the rules that protect us from a dishonest or careless client. */
class OrderServiceTest {

    private final OrderRepository orders = mock(OrderRepository.class);
    private final MenuItemRepository menuItems = mock(MenuItemRepository.class);
    private final BranchRepository branches = mock(BranchRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final PaymentGateway gateway = mock(PaymentGateway.class);
    private final TransactionTemplate tx = mock(TransactionTemplate.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-01-01T12:00:00Z"), ZoneOffset.UTC);

    private OrderService service;
    // Entities have protected no-arg constructors (JPA only); BeanUtils can still instantiate them.
    private final Branch branch = BeanUtils.instantiateClass(Branch.class);

    @BeforeEach
    void setUp() {
        service = new OrderService(orders, menuItems, branches, users, gateway, null /* delivery settings: pick-up orders only */, clock, tx, events, "http://localhost:5173/");
        ReflectionTestUtils.setField(branch, "id", 1L);
        when(branches.findById(1L)).thenReturn(Optional.of(branch));
        when(orders.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));
        // Run the transactional callback directly (no real transaction in a unit test).
        when(tx.execute(any())).thenAnswer(inv -> inv.<TransactionCallback<Object>>getArgument(0).doInTransaction(null));
    }

    private static MenuItem item(long id, String name, String price, boolean available) {
        MenuItem m = BeanUtils.instantiateClass(MenuItem.class);
        ReflectionTestUtils.setField(m, "id", id);
        ReflectionTestUtils.setField(m, "name", name);
        ReflectionTestUtils.setField(m, "price", new BigDecimal(price));
        ReflectionTestUtils.setField(m, "available", available);
        return m;
    }

    private static CreateOrderRequest req(CreateOrderRequest.Line... lines) {
        return new CreateOrderRequest(1L, List.of(lines));
    }

    @Test
    void totalIsComputedFromDatabasePrices() {
        when(menuItems.findAllById(any())).thenReturn(List.of(item(1, "Pizza", "10.50", true), item(2, "Cola", "2.50", true)));

        OrderDto dto = service.create(5L, req(new CreateOrderRequest.Line(1L, 2), new CreateOrderRequest.Line(2L, 1)));

        assertThat(dto.total()).isEqualByComparingTo("23.50");
        assertThat(dto.items()).extracting(OrderDto.Line::unitPrice)
                .usingComparatorForType(BigDecimal::compareTo, BigDecimal.class)
                .containsExactly(new BigDecimal("10.50"), new BigDecimal("2.50"));
    }

    @Test
    void duplicateLinesAreMergedSoTheCapCannotBeDodged() {
        when(menuItems.findAllById(any())).thenReturn(List.of(item(1, "Pizza", "10.00", true)));

        // 15 + 10 = 25 > 20 in total
        assertThatThrownBy(() -> service.create(5L,
                req(new CreateOrderRequest.Line(1L, 15), new CreateOrderRequest.Line(1L, 10))))
                .isInstanceOf(BusinessRuleException.class);
        verify(orders, never()).save(any());
    }

    @Test
    void unavailableOrUnknownItemsAreRejectedAndNothingIsSaved() {
        when(menuItems.findAllById(any())).thenReturn(List.of(item(1, "Pizza", "10.00", false)));

        assertThatThrownBy(() -> service.create(5L, req(new CreateOrderRequest.Line(1L, 1))))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> service.create(5L, req(new CreateOrderRequest.Line(99L, 1))))
                .isInstanceOf(BusinessRuleException.class);
        verify(orders, never()).save(any());
    }

    @Test
    void unknownBranchIsNotFound() {
        when(branches.findById(42L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.create(5L,
                new CreateOrderRequest(42L, List.of(new CreateOrderRequest.Line(1L, 1)))))
                .isInstanceOf(NotFoundException.class);
    }

    // ---- confirmPayment ----

    private Order pendingOrderWithReference(String ref) {
        Order o = new Order(null, branch, Instant.now(clock));
        o.attachPaymentReference(ref);
        when(orders.findByIdAndUserId(10L, 5L)).thenReturn(Optional.of(o));
        return o;
    }

    @Test
    void confirmMarksOrderPaidOnlyWhenProviderSaysPaid() {
        Order o = pendingOrderWithReference("ref_1");
        when(gateway.isPaid("ref_1")).thenReturn(true);

        OrderDto dto = service.confirmPayment(5L, 10L, "ref_1");

        assertThat(dto.status()).isEqualTo("PAID");
        assertThat(o.getPaidAt()).isNotNull();
        verify(events).publishEvent(any(com.dinecentral.order.OrderChangedEvent.class)); // live screens are told
    }

    @Test
    void confirmRejectsWhenProviderSaysNotPaid() {
        pendingOrderWithReference("ref_1");
        when(gateway.isPaid("ref_1")).thenReturn(false);

        assertThatThrownBy(() -> service.confirmPayment(5L, 10L, "ref_1"))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void confirmRejectsAReferenceThatBelongsToAnotherOrder() {
        pendingOrderWithReference("ref_1");

        assertThatThrownBy(() -> service.confirmPayment(5L, 10L, "someone_elses_paid_session"))
                .isInstanceOf(BusinessRuleException.class);
        verify(gateway, never()).isPaid(any());
    }

    @Test
    void confirmIsIdempotentForAlreadyPaidOrders() {
        Order o = pendingOrderWithReference("ref_1");
        o.markPaid(Instant.now(clock));

        OrderDto dto = service.confirmPayment(5L, 10L, "ref_1");

        assertThat(dto.status()).isEqualTo("PAID");
        verify(gateway, never()).isPaid(any()); // no second provider call
    }

    @Test
    void losingARaceToAConcurrentConfirmReturnsThePaidOrderInsteadOfAnError() {
        Order o = pendingOrderWithReference("ref_1");
        o.markPaid(Instant.now(clock)); // the "winner" request has already paid it
        // our own attempt fails at commit with an optimistic-lock conflict
        doThrow(new OptimisticLockingFailureException("version conflict")).when(tx).execute(any());

        OrderDto dto = service.confirmPayment(5L, 10L, "ref_1");

        assertThat(dto.status()).isEqualTo("PAID");
    }

    @Test
    void aConflictThatLeftTheOrderUnpaidIsStillReportedAsAConflict() {
        pendingOrderWithReference("ref_1"); // still PENDING_PAYMENT
        doThrow(new OptimisticLockingFailureException("version conflict")).when(tx).execute(any());

        assertThatThrownBy(() -> service.confirmPayment(5L, 10L, "ref_1"))
                .isInstanceOf(OptimisticLockingFailureException.class);
    }

    @Test
    void otherUsersOrderLooksLikeItDoesNotExist() {
        when(orders.findByIdAndUserId(10L, 99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getMine(99L, 10L)).isInstanceOf(NotFoundException.class);
    }
}

package com.dinecentral.chat;

import com.dinecentral.auth.AuthUser;
import com.dinecentral.common.BadRequestException;
import com.dinecentral.common.BusinessRuleException;
import com.dinecentral.common.NotFoundException;
import com.dinecentral.order.Order;
import com.dinecentral.order.OrderRepository;
import com.dinecentral.order.OrderStatus;
import com.dinecentral.user.Role;
import com.dinecentral.user.User;
import com.dinecentral.user.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The rules of the order chat. Who may talk, when, and how much, all in one place so the WebSocket
 * layer (and the plain HTTP history call) cannot bypass them.
 *
 *  - Who: the customer who owns the order, kitchen / counter staff of the order's branch, any manager.
 *    Anyone else gets "not found", exactly like a missing order, so order ids cannot be probed.
 *  - When: the chat opens once the order is paid. Messages can be sent while it is PAID, PREPARING or
 *    READY. After hand-over the conversation stays readable but is closed.
 *  - How much: a message is 1 to 300 characters, and one order holds at most 100 messages.
 */
@Service
public class ChatService {

    public static final int MAX_LENGTH = 300;
    public static final int MAX_MESSAGES_PER_ORDER = 100;
    private static final Set<OrderStatus> OPEN = EnumSet.of(OrderStatus.PAID, OrderStatus.PREPARING, OrderStatus.READY, OrderStatus.OUT_FOR_DELIVERY);

    private final OrderRepository orders;
    private final OrderMessageRepository messages;
    private final UserRepository users;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public ChatService(OrderRepository orders, OrderMessageRepository messages, UserRepository users,
                       ApplicationEventPublisher events, Clock clock) {
        this.orders = orders;
        this.messages = messages;
        this.users = users;
        this.events = events;
        this.clock = clock;
    }

    /** True while the order is still being worked on, i.e. while new messages are welcome. */
    public static boolean isOpen(OrderStatus status) {
        return OPEN.contains(status);
    }

    /** What a person is allowed to do in an order's chat. */
    public record Access(boolean canSend, List<ChatMessageDto> history, Long ownerId, Long branchId) {
    }

    /** Checks the person may enter this order's chat and returns the conversation so far. */
    @Transactional(readOnly = true)
    public Access open(AuthUser me, Long orderId) {
        Order order = authorize(me, orderId);
        List<ChatMessageDto> history = messages.findByOrderIdOrderByIdAsc(orderId).stream().map(ChatMessageDto::from).toList();
        return new Access(OPEN.contains(order.getStatus()), history, order.getUser().getId(), order.getBranch().getId());
    }

    @Transactional
    public ChatMessageDto post(AuthUser me, Long orderId, String rawBody) {
        Order order = authorize(me, orderId);
        String body = rawBody == null ? "" : rawBody.strip();
        if (body.isEmpty()) {
            throw new BadRequestException("Write a message first");
        }
        if (body.length() > MAX_LENGTH) {
            throw new BadRequestException("Messages can be at most " + MAX_LENGTH + " characters");
        }
        if (!OPEN.contains(order.getStatus())) {
            throw new BusinessRuleException("This order is finished, so the chat is closed");
        }
        if (messages.countByOrderId(orderId) >= MAX_MESSAGES_PER_ORDER) {
            throw new BusinessRuleException("This chat has reached its message limit");
        }
        User sender = users.findById(me.id()).orElseThrow(() -> new NotFoundException("User not found"));
        OrderMessage saved = messages.save(new OrderMessage(orderId, sender.getId(), sender.getRole().name(), sender.getFullName(), body, Instant.now(clock)));
        events.publishEvent(new ChatMessagePostedEvent(ChatMessageDto.from(saved), order.getBranch().getId()));
        return ChatMessageDto.from(saved);
    }

    private Order authorize(AuthUser me, Long orderId) {
        Order order = orders.findById(orderId).orElseThrow(() -> notFound(orderId));
        if (me.role() == Role.CUSTOMER) {
            if (!order.getUser().getId().equals(me.id())) {
                throw notFound(orderId);
            }
        } else {
            User staff = users.findById(me.id()).orElseThrow(() -> new NotFoundException("User not found"));
            if (!staff.isActive()) {
                throw new AccessDeniedException("This account is deactivated");
            }
            if (me.role() != Role.MANAGER && !order.getBranch().getId().equals(staff.getBranchId())) {
                throw notFound(orderId);
            }
        }
        // A rider may join only the order they are delivering.
        if (me.role() == Role.RIDER && (order.getRider() == null || !order.getRider().getId().equals(me.id()))) {
            throw notFound(orderId);
        }
        // Unpaid and cancelled orders have no chat: nobody is cooking anything yet.
        if (!order.getStatus().isPaidOrBeyond()) {
            throw notFound(orderId);
        }
        return order;
    }

    private static NotFoundException notFound(Long orderId) {
        return new NotFoundException("Order " + orderId + " not found");
    }
}

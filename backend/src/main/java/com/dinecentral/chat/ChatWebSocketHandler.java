package com.dinecentral.chat;

import com.dinecentral.auth.AuthUser;
import com.dinecentral.auth.JwtService;
import com.dinecentral.common.BadRequestException;
import com.dinecentral.common.BusinessRuleException;
import com.dinecentral.common.NotFoundException;
import com.dinecentral.live.OrderEventBroadcaster;
import com.dinecentral.order.OrderChangedEvent;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;

/**
 * The customer-to-kitchen chat, over a WebSocket (a two-way connection that stays open).
 *
 * THE CONVERSATION (all frames are small JSON objects):
 *   browser -> {"type":"join","orderId":42,"token":"<login token>"}   first thing, within 10 seconds
 *   server  -> {"type":"joined","orderId":42,"canSend":true,"messages":[...]}
 *   browser -> {"type":"message","body":"Please make it less spicy"}
 *   server  -> {"type":"message","message":{...}}      to EVERYONE in that order's chat, sender included
 *   server  -> {"type":"status","canSend":false}       when the order is handed over: the chat closes
 *   server  -> {"type":"presence","customerOnline":true,"restaurantOnline":false}   who is reachable right now
 *   browser -> {"type":"ping"}   server -> {"type":"pong"}   keeps idle connections alive
 *   server  -> {"type":"error","message":"..."}         something was refused (the connection stays open)
 *
 * WHY THE LOGIN TOKEN GOES IN THE FIRST MESSAGE: a browser cannot attach an Authorization header to a
 * WebSocket, and putting the token in the URL would leave it in server logs. So the connection is
 * accepted but useless until a valid "join" arrives. Every rule (who may join, may send, how often)
 * is then checked by ChatService on the server; the browser is never trusted.
 *
 * LIMIT: connections live in this server's memory (one backend instance). Several instances would
 * need a shared message bus such as Redis pub/sub between them.
 */
@Component
public class ChatWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(ChatWebSocketHandler.class);

    static final int MAX_CONNECTIONS = 1000;
    static final long JOIN_DEADLINE_MS = 10_000;
    static final int MAX_FRAME_CHARS = 4 * 1024;
    static final long IDLE_TIMEOUT_MS = 5 * 60 * 1000L;
    static final int RATE_LIMIT_MESSAGES = 8;
    static final long RATE_LIMIT_WINDOW_MS = 10_000;

    /** Everything we know about one open connection. */
    private static final class Conn {
        final ConcurrentWebSocketSessionDecorator session;
        final long connectedAt = System.currentTimeMillis();
        final Deque<Long> sendTimes = new ArrayDeque<>();
        volatile long lastSeen = System.currentTimeMillis();
        volatile AuthUser user;
        volatile Long orderId;
        volatile Long ownerId; // the customer of that order
        volatile Long branchId;

        Conn(ConcurrentWebSocketSessionDecorator session) {
            this.session = session;
        }

        boolean joined() {
            return orderId != null;
        }
    }

    private final ChatService chat;
    private final JwtService jwt;
    private final ObjectMapper json;
    private final OrderEventBroadcaster broadcaster;

    private final Map<String, Conn> connections = new ConcurrentHashMap<>();
    private final Map<Long, Set<Conn>> rooms = new ConcurrentHashMap<>();

    /** The last presence sent to each order's chat, so we only speak up when it changes. */
    private final Map<Long, String> lastPresence = new ConcurrentHashMap<>();

    public ChatWebSocketHandler(ChatService chat, JwtService jwt, ObjectMapper json, OrderEventBroadcaster broadcaster) {
        this.chat = chat;
        this.jwt = jwt;
        this.json = json;
        this.broadcaster = broadcaster;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession raw) throws Exception {
        if (connections.size() >= MAX_CONNECTIONS) {
            log.warn("Chat connection refused: {} open connections", MAX_CONNECTIONS);
            raw.close(CloseStatus.SERVICE_OVERLOAD);
            return;
        }
        // The decorator makes it safe for several threads to send to one connection and drops clients that cannot keep up.
        connections.put(raw.getId(), new Conn(new ConcurrentWebSocketSessionDecorator(raw, 5_000, 32 * 1024)));
    }

    @Override
    protected void handleTextMessage(WebSocketSession raw, TextMessage text) {
        Conn conn = connections.get(raw.getId());
        if (conn == null) {
            return;
        }
        conn.lastSeen = System.currentTimeMillis();
        if (text.getPayloadLength() > MAX_FRAME_CHARS) { // chat frames are tiny; a big one is abuse
            refuse(conn, "That message is too large");
            return;
        }
        JsonNode node;
        try {
            node = json.readTree(text.getPayload());
        } catch (IOException e) {
            error(conn, "That message could not be read");
            return;
        }
        switch (node.path("type").asText("")) {
            case "join" -> join(conn, node);
            case "message" -> post(conn, node);
            case "ping" -> send(conn, json.createObjectNode().put("type", "pong"));
            default -> error(conn, "Unknown message type");
        }
    }

    private void join(Conn conn, JsonNode node) {
        if (conn.joined()) {
            error(conn, "You already joined a chat on this connection");
            return;
        }
        AuthUser me = jwt.verify(node.path("token").asText("")).orElse(null);
        if (me == null) {
            refuse(conn, "Please sign in again");
            return;
        }
        long orderId = node.path("orderId").asLong(-1);
        ChatService.Access access;
        try {
            access = chat.open(me, orderId);
        } catch (NotFoundException | AccessDeniedException e) {
            refuse(conn, "That chat is not available");
            return;
        }
        conn.user = me;
        conn.ownerId = access.ownerId();
        conn.branchId = access.branchId();
        conn.orderId = orderId;
        rooms.computeIfAbsent(orderId, id -> ConcurrentHashMap.newKeySet()).add(conn);

        ObjectNode joined = json.createObjectNode().put("type", "joined").put("orderId", orderId).put("canSend", access.canSend());
        joined.set("messages", json.valueToTree(access.history()));
        send(conn, joined);
        send(conn, presence(orderId, conn)); // the newcomer always learns who is there
        announcePresence(orderId);           // the others only if something changed
    }

    /**
     * "Online" means reachable right now. The customer: their chat or their live order page is open.
     * The restaurant: a staff member has this chat open, or any kitchen/counter screen of the branch is on.
     */
    private ObjectNode presence(Long orderId, Conn any) {
        Set<Conn> room = rooms.getOrDefault(orderId, Set.of());
        boolean customer = room.stream().anyMatch(c -> c.user.id().equals(c.ownerId))
                || broadcaster.hasSubscribers(OrderEventBroadcaster.orderTopic(orderId));
        boolean restaurant = room.stream().anyMatch(c -> !c.user.id().equals(c.ownerId))
                || broadcaster.hasSubscribers(OrderEventBroadcaster.branchTopic(any.branchId));
        return json.createObjectNode().put("type", "presence").put("customerOnline", customer).put("restaurantOnline", restaurant);
    }

    private void announcePresence(Long orderId) {
        Set<Conn> room = rooms.get(orderId);
        Conn any = room == null ? null : room.stream().findFirst().orElse(null);
        if (any == null) {
            lastPresence.remove(orderId);
            return;
        }
        ObjectNode frame = presence(orderId, any);
        if (!frame.toString().equals(lastPresence.put(orderId, frame.toString()))) {
            sendToRoom(orderId, frame);
        }
    }

    /** Live screens come and go without telling the chat, so look again every few seconds. */
    @Scheduled(fixedRate = 3_000)
    public void refreshPresence() {
        rooms.keySet().forEach(this::announcePresence);
    }

    private void post(Conn conn, JsonNode node) {
        if (!conn.joined()) {
            error(conn, "Join a chat first");
            return;
        }
        if (tooFast(conn)) {
            error(conn, "You are sending messages too quickly. Please wait a moment.");
            return;
        }
        try {
            chat.post(conn.user, conn.orderId, node.path("body").asText(""));
            // No reply here: every participant, the sender included, receives the saved message via onPosted().
        } catch (BadRequestException | BusinessRuleException | NotFoundException | AccessDeniedException e) {
            error(conn, e.getMessage());
        } catch (RuntimeException e) {
            log.warn("Chat message failed", e);
            error(conn, "The message could not be sent");
        }
    }

    /** Sliding window: at most RATE_LIMIT_MESSAGES per RATE_LIMIT_WINDOW_MS per connection. */
    private boolean tooFast(Conn conn) {
        long now = System.currentTimeMillis();
        while (!conn.sendTimes.isEmpty() && now - conn.sendTimes.peekFirst() > RATE_LIMIT_WINDOW_MS) {
            conn.sendTimes.pollFirst();
        }
        if (conn.sendTimes.size() >= RATE_LIMIT_MESSAGES) {
            return true;
        }
        conn.sendTimes.addLast(now);
        return false;
    }

    /** Runs only AFTER the message is safely saved, so nobody sees a message that then vanishes. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPosted(ChatMessagePostedEvent e) {
        ObjectNode frame = json.createObjectNode().put("type", "message");
        frame.set("message", json.valueToTree(e.message()));
        sendToRoom(e.message().orderId(), frame);
        // Also tell the branch's kitchen screens (the existing live stream) so a card can show "new message".
        broadcaster.publish(OrderEventBroadcaster.branchTopic(e.branchId()), "chat-message",
                "{\"orderId\":" + e.message().orderId() + ",\"senderRole\":\"" + e.message().senderRole() + "\"}");
    }

    /** When the order is handed over (or otherwise leaves the working stages), tell the chat to close. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderChanged(OrderChangedEvent e) {
        sendToRoom(e.orderId(), json.createObjectNode().put("type", "status").put("canSend", ChatService.isOpen(e.status())));
    }

    private void sendToRoom(Long orderId, ObjectNode frame) {
        Set<Conn> room = rooms.get(orderId);
        if (room == null) {
            return;
        }
        for (Conn c : room) {
            send(c, frame);
        }
    }

    private void send(Conn conn, ObjectNode frame) {
        try {
            conn.session.sendMessage(new TextMessage(json.writeValueAsString(frame)));
        } catch (Exception ex) {
            drop(conn);
        }
    }

    private void error(Conn conn, String message) {
        send(conn, json.createObjectNode().put("type", "error").put("message", message));
    }

    /** A refusal that also ends the connection (bad token, no access). */
    private void refuse(Conn conn, String message) {
        error(conn, message);
        try {
            conn.session.close(CloseStatus.POLICY_VIOLATION);
        } catch (IOException ignored) {
            // already gone
        }
        drop(conn);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession raw, CloseStatus status) {
        Conn conn = connections.get(raw.getId());
        if (conn != null) {
            drop(conn);
        }
    }

    @Override
    public void handleTransportError(WebSocketSession raw, Throwable exception) {
        Conn conn = connections.get(raw.getId());
        if (conn != null) {
            drop(conn);
        }
    }

    private void drop(Conn conn) {
        connections.remove(conn.session.getId());
        Long orderId = conn.orderId;
        if (orderId != null) {
            Set<Conn> room = rooms.get(orderId);
            if (room != null) {
                room.remove(conn);
                if (room.isEmpty()) {
                    rooms.remove(orderId, room);
                }
            }
            announcePresence(orderId);
        }
        try {
            conn.session.close();
        } catch (IOException ignored) {
            // already closed
        }
    }

    /**
     * Housekeeping: a connection that never says who it is must not hang around, and neither should one that
     * went silent (browsers ping every 25 s, so 5 minutes of silence means the page is gone).
     */
    @Scheduled(fixedRate = 5_000)
    public void closeUnidentified() {
        long now = System.currentTimeMillis();
        for (Conn c : connections.values()) {
            if (!c.joined() && now - c.connectedAt > JOIN_DEADLINE_MS) {
                refuse(c, "Joining took too long");
            } else if (now - c.lastSeen > IDLE_TIMEOUT_MS) {
                refuse(c, "Connection idle for too long");
            }
        }
    }

    int connectionCount() {
        return connections.size();
    }
}

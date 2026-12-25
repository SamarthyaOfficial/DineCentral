package com.dinecentral.chat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dinecentral.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;

/** The order chat over a REAL WebSocket against the real app and database. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ChatIntegrationTest extends AbstractIntegrationTest {

    @LocalServerPort int port;
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private final java.util.List<Client> open = new java.util.ArrayList<>();

    @AfterEach
    void closeAll() throws Exception {
        for (Client c : open) {
            if (c.session != null && c.session.isOpen()) {
                c.session.close();
            }
        }
    }

    /** A tiny test browser: connects, records every frame it receives. */
    private class Client extends TextWebSocketHandler {
        final BlockingQueue<JsonNode> frames = new LinkedBlockingQueue<>();
        final BlockingQueue<JsonNode> presence = new LinkedBlockingQueue<>(); // kept apart: it can arrive at any time
        volatile WebSocketSession session;
        volatile CloseStatus closed;

        Client() throws Exception {
            WebSocketHttpHeaders headers = new WebSocketHttpHeaders();
            headers.setOrigin("http://localhost:5173");
            session = new StandardWebSocketClient().execute(this, headers, URI.create("ws://localhost:" + port + "/ws/chat")).get(5, TimeUnit.SECONDS);
            open.add(this);
        }

        @Override
        protected void handleTextMessage(WebSocketSession s, TextMessage m) throws Exception {
            JsonNode frame = json.readTree(m.getPayload());
            (frame.path("type").asText().equals("presence") ? presence : frames).add(frame);
        }

        @Override
        public void afterConnectionClosed(WebSocketSession s, CloseStatus status) {
            closed = status;
        }

        void say(String text) throws Exception {
            session.sendMessage(new TextMessage(text));
        }

        void join(String bearer, long orderId) throws Exception {
            say("{\"type\":\"join\",\"orderId\":" + orderId + ",\"token\":\"" + bearer.substring(7) + "\"}");
        }

        void send(String body) throws Exception {
            say(json.writeValueAsString(json.createObjectNode().put("type", "message").put("body", body)));
        }

        JsonNode next() throws Exception {
            JsonNode f = frames.poll(5, TimeUnit.SECONDS);
            assertThat(f).as("a frame within 5 s").isNotNull();
            return f;
        }

        /** Waits until a presence frame reports this value (earlier, older frames are skipped). */
        void awaitPresence(String who, boolean online) throws Exception {
            for (JsonNode f = presence.poll(8, TimeUnit.SECONDS); f != null; f = presence.poll(8, TimeUnit.SECONDS)) {
                if (f.get(who).asBoolean() == online) {
                    return;
                }
            }
            throw new AssertionError(who + " never became " + online);
        }

        void awaitClosed() throws Exception {
            for (int i = 0; i < 50 && closed == null; i++) {
                Thread.sleep(100);
            }
            assertThat(closed).as("connection closed by server").isNotNull();
        }
    }

    // ---- setup helpers (same flow as FulfilmentIntegrationTest) ----

    private String login(String email) throws Exception {
        String res = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"Password123!\"}")).andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(res).get("token").asText();
    }

    private String newCustomer() throws Exception {
        String res = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"c-" + UUID.randomUUID() + "@test.com\",\"password\":\"correct-horse\",\"fullName\":\"Hungry Hana\"}"))
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(res).get("token").asText();
    }

    private long dishId() throws Exception {
        return json.readTree(mvc.perform(get("/api/menu-items").param("q", "Tiramisu")).andReturn().getResponse().getContentAsString()).get(0).get("id").asLong();
    }

    private long createdOrder(String customer, long branchId) throws Exception {
        String created = mvc.perform(post("/api/orders").header("Authorization", customer).contentType(MediaType.APPLICATION_JSON)
                .content("{\"branchId\":" + branchId + ",\"items\":[{\"menuItemId\":" + dishId() + ",\"quantity\":1}]}"))
                .andReturn().getResponse().getContentAsString();
        return json.readTree(created).get("id").asLong();
    }

    private long paidOrder(String customer, long branchId) throws Exception {
        long id = createdOrder(customer, branchId);
        String url = json.readTree(mvc.perform(post("/api/orders/" + id + "/checkout").header("Authorization", customer))
                .andReturn().getResponse().getContentAsString()).get("checkoutUrl").asText();
        mvc.perform(post("/api/orders/" + id + "/confirm-payment").header("Authorization", customer).contentType(MediaType.APPLICATION_JSON)
                .content("{\"reference\":\"" + url.substring(url.indexOf("session_id=") + 11) + "\"}")).andExpect(status().isOk());
        return id;
    }

    // ---- tests ----

    @Test
    void customerAndKitchenTalkInRealTime() throws Exception {
        String customer = newCustomer(), kitchen = login("kitchen@dinecentral.local");
        long id = paidOrder(customer, 1);

        Client hana = new Client();
        hana.join(customer, id);
        JsonNode joined = hana.next();
        assertThat(joined.get("type").asText()).isEqualTo("joined");
        assertThat(joined.get("canSend").asBoolean()).isTrue();
        assertThat(joined.get("messages")).isEmpty();

        Client cook = new Client();
        cook.join(kitchen, id);
        assertThat(cook.next().get("type").asText()).isEqualTo("joined");

        hana.send("Please make it less sweet");
        for (Client c : new Client[]{hana, cook}) { // the sender ALSO receives the saved message
            JsonNode m = c.next();
            assertThat(m.get("type").asText()).isEqualTo("message");
            assertThat(m.at("/message/body").asText()).isEqualTo("Please make it less sweet");
            assertThat(m.at("/message/senderRole").asText()).isEqualTo("CUSTOMER");
            assertThat(m.at("/message/senderName").asText()).isEqualTo("Hungry Hana");
        }

        cook.send("No problem, going light on the sugar.");
        assertThat(hana.next().at("/message/senderRole").asText()).isEqualTo("KITCHEN");
        cook.next();

        // Reconnecting later shows the whole conversation, and plain HTTP history agrees.
        Client again = new Client();
        again.join(customer, id);
        assertThat(again.next().get("messages")).hasSize(2);
        mvc.perform(get("/api/chat/orders/" + id + "/messages").header("Authorization", customer)).andExpect(status().isOk());
    }

    @Test
    void eachSideSeesWhetherTheOtherIsOnline() throws Exception {
        String customer = newCustomer(), kitchen = login("kitchen@dinecentral.local");
        long id = paidOrder(customer, 1);

        Client hana = new Client();
        hana.join(customer, id);
        assertThat(hana.next().get("type").asText()).isEqualTo("joined");
        hana.awaitPresence("restaurantOnline", false);

        Client cook = new Client();
        cook.join(kitchen, id);
        cook.next();
        cook.awaitPresence("customerOnline", true);
        hana.awaitPresence("restaurantOnline", true);

        cook.session.close();
        hana.awaitPresence("restaurantOnline", false);
    }

    @Test
    void strangersCannotJoinAndUnpaidOrdersHaveNoChat() throws Exception {
        String owner = newCustomer(), stranger = newCustomer();
        long paid = paidOrder(owner, 1);
        long unpaid = createdOrder(owner, 1);

        Client nosy = new Client();
        nosy.join(stranger, paid);
        assertThat(nosy.next().get("type").asText()).isEqualTo("error");
        nosy.awaitClosed();

        Client early = new Client();
        early.join(owner, unpaid);
        assertThat(early.next().get("type").asText()).isEqualTo("error");

        mvc.perform(get("/api/chat/orders/" + paid + "/messages").header("Authorization", stranger)).andExpect(status().isNotFound());
        mvc.perform(get("/api/chat/orders/" + paid + "/messages")).andExpect(status().isUnauthorized());
    }

    @Test
    void kitchenOfAnotherBranchIsRefusedButManagersMayJoin() throws Exception {
        String customer = newCustomer(), kitchen = login("kitchen@dinecentral.local"), manager = login("manager@dinecentral.local");
        long riverside = paidOrder(customer, 2); // the demo kitchen works at branch 1

        Client cook = new Client();
        cook.join(kitchen, riverside);
        assertThat(cook.next().get("type").asText()).isEqualTo("error");

        Client boss = new Client();
        boss.join(manager, riverside);
        assertThat(boss.next().get("type").asText()).isEqualTo("joined");
    }

    @Test
    void badTokensAndSilentConnectionsAreRefused() throws Exception {
        Client forger = new Client();
        forger.say("{\"type\":\"join\",\"orderId\":1,\"token\":\"not-a-real-token\"}");
        assertThat(forger.next().get("type").asText()).isEqualTo("error");
        forger.awaitClosed();

        Client chatterbox = new Client(); // talks before joining
        chatterbox.send("hello?");
        JsonNode e = chatterbox.next();
        assertThat(e.get("type").asText()).isEqualTo("error");
        assertThat(chatterbox.closed).isNull(); // a mistake, not an attack: stays connected
    }

    @Test
    void badMessagesAreRejectedWithoutBreakingTheConnection() throws Exception {
        String customer = newCustomer();
        long id = paidOrder(customer, 1);
        Client hana = new Client();
        hana.join(customer, id);
        hana.next();

        hana.send("   ");
        assertThat(hana.next().get("type").asText()).isEqualTo("error");
        hana.send("x".repeat(ChatService.MAX_LENGTH + 1));
        assertThat(hana.next().get("type").asText()).isEqualTo("error");
        hana.say("this is not json");
        assertThat(hana.next().get("type").asText()).isEqualTo("error");

        hana.send("still works");
        assertThat(hana.next().at("/message/body").asText()).isEqualTo("still works");
    }

    @Test
    void sendingTooFastIsSlowedDown() throws Exception {
        String customer = newCustomer();
        long id = paidOrder(customer, 1);
        Client hana = new Client();
        hana.join(customer, id);
        hana.next();

        for (int i = 0; i < ChatWebSocketHandler.RATE_LIMIT_MESSAGES + 2; i++) {
            hana.send("spam " + i);
        }
        int messages = 0, errors = 0;
        for (int i = 0; i < ChatWebSocketHandler.RATE_LIMIT_MESSAGES + 2; i++) {
            String type = hana.next().get("type").asText();
            if (type.equals("message")) messages++;
            else if (type.equals("error")) errors++;
        }
        assertThat(messages).isEqualTo(ChatWebSocketHandler.RATE_LIMIT_MESSAGES);
        assertThat(errors).isEqualTo(2);
    }

    @Test
    void chatClosesWhenTheOrderIsHandedOver() throws Exception {
        String customer = newCustomer(), kitchen = login("kitchen@dinecentral.local"), counter = login("staff@dinecentral.local");
        long id = paidOrder(customer, 1);
        Client hana = new Client();
        hana.join(customer, id);
        hana.next();

        for (String s : new String[]{"PREPARING", "READY"}) {
            mvc.perform(post("/api/kitchen/orders/" + id + "/status").header("Authorization", kitchen).contentType(MediaType.APPLICATION_JSON)
                    .content("{\"status\":\"" + s + "\"}")).andExpect(status().isOk());
        }
        // Each status change is announced; while cooking the chat stays open.
        assertThat(hana.next().get("canSend").asBoolean()).isTrue();
        assertThat(hana.next().get("canSend").asBoolean()).isTrue();

        mvc.perform(post("/api/counter/orders/" + id + "/complete").header("Authorization", counter)).andExpect(status().isOk());
        JsonNode closing = hana.next();
        assertThat(closing.get("type").asText()).isEqualTo("status");
        assertThat(closing.get("canSend").asBoolean()).isFalse();

        hana.send("one more thing");
        assertThat(hana.next().get("type").asText()).isEqualTo("error");
    }
}

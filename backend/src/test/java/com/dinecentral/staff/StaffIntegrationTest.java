package com.dinecentral.staff;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dinecentral.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

class StaffIntegrationTest extends AbstractIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    record Emp(long id, String email, String token) {
    }

    private String loginToken(String email, String password) throws Exception {
        String res = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}")).andReturn().getResponse().getContentAsString();
        JsonNode n = json.readTree(res);
        return n.has("token") ? "Bearer " + n.get("token").asText() : null;
    }

    private String manager() throws Exception {
        return loginToken("manager@dinecentral.local", "Password123!");
    }

    /** The manager creates a fresh employee, who then logs in. Each test gets its own people. */
    private Emp newEmployee(String role, int branchId) throws Exception {
        String email = "emp-" + UUID.randomUUID() + "@dinecentral.local";
        String res = mvc.perform(post("/api/manager/employees").header("Authorization", manager()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"fullName\":\"Test " + role + "\",\"role\":\"" + role + "\",\"branchId\":" + branchId
                        + ",\"password\":\"first-pass-123\",\"jobTitle\":\"Tester\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return new Emp(json.readTree(res).get("id").asLong(), email, loginToken(email, "first-pass-123"));
    }

    /** POST with the given login, expecting a specific HTTP status. */
    private void act(String token, String path, int expected) throws Exception {
        mvc.perform(post(path).header("Authorization", token)).andExpect(status().is(expected));
    }

    // ---------------- time clock ----------------

    @Test
    void clockInThenOutWithSessionHistory() throws Exception {
        Emp cook = newEmployee("KITCHEN", 1);
        mvc.perform(get("/api/me/clock").header("Authorization", cook.token())).andExpect(jsonPath("$.clockedIn", is(false)));

        act(cook.token(), "/api/me/clock/in", 200);
        mvc.perform(get("/api/me/clock").header("Authorization", cook.token()))
                .andExpect(jsonPath("$.clockedIn", is(true))).andExpect(jsonPath("$.since").isNotEmpty())
                .andExpect(jsonPath("$.recent", hasSize(1)));

        act(cook.token(), "/api/me/clock/in", 409);   // already in
        Thread.sleep(1100);                              // clock-out must be strictly after clock-in
        act(cook.token(), "/api/me/clock/out", 200);
        act(cook.token(), "/api/me/clock/out", 409);   // not clocked in any more
        mvc.perform(get("/api/me/clock").header("Authorization", cook.token()))
                .andExpect(jsonPath("$.clockedIn", is(false))).andExpect(jsonPath("$.recent[0].clockOut").isNotEmpty());
    }

    @Test
    void sixSimultaneousClockInTapsProduceExactlyOneSession() throws Exception {
        Emp cook = newEmployee("KITCHEN", 1);
        var pool = Executors.newFixedThreadPool(6);
        var start = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            results.add(pool.submit(() -> {
                start.await();
                return mvc.perform(post("/api/me/clock/in").header("Authorization", cook.token())).andReturn().getResponse().getStatus();
            }));
        }
        start.countDown();
        List<Integer> codes = new ArrayList<>();
        for (var f : results) codes.add(f.get());
        pool.shutdown();

        assertThat(codes).filteredOn(c -> c == 200).hasSize(1);          // exactly one winner
        assertThat(codes).filteredOn(c -> c != 200).allMatch(c -> c == 409); // everyone else is told "conflict", never a 500
        mvc.perform(get("/api/me/clock").header("Authorization", cook.token())).andExpect(jsonPath("$.recent", hasSize(1)));
    }

    @Test
    void onlyKitchenAndCounterStaffHaveATimeClock() throws Exception {
        String customer = "Bearer " + json.readTree(mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"c-" + UUID.randomUUID() + "@t.com\",\"password\":\"correct-horse\",\"fullName\":\"C\"}"))
                .andReturn().getResponse().getContentAsString()).get("token").asText();
        mvc.perform(get("/api/me/clock").header("Authorization", customer)).andExpect(status().isForbidden());
        mvc.perform(get("/api/me/clock").header("Authorization", manager())).andExpect(status().isForbidden());
        mvc.perform(get("/api/me/clock")).andExpect(status().isUnauthorized());
    }

    // ---------------- employees ----------------

    @Test
    void aManagerCreatesAnEmployeeWhoCanThenLogIn() throws Exception {
        Emp waiter = newEmployee("STAFF", 2);
        mvc.perform(get("/api/auth/me").header("Authorization", waiter.token()))
                .andExpect(jsonPath("$.role", is("STAFF"))).andExpect(jsonPath("$.branchId", is(2)));
        mvc.perform(get("/api/manager/employees").param("branchId", "2").header("Authorization", manager()))
                .andExpect(jsonPath("$[?(@.id == " + waiter.id() + ")].jobTitle").value("Tester"))
                .andExpect(jsonPath("$[?(@.id == " + waiter.id() + ")].hiredOn").isNotEmpty());
    }

    @Test
    void employeeCreationRejectsBadInput() throws Exception {
        String m = manager();
        String base = "\"fullName\":\"X\",\"branchId\":1,\"password\":\"long-enough-1\"";
        // managers and customers cannot be created here; an unknown role is rejected too
        for (String role : List.of("MANAGER", "CUSTOMER", "WIZARD")) {
            mvc.perform(post("/api/manager/employees").header("Authorization", m).contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"" + UUID.randomUUID() + "@t.com\",\"role\":\"" + role + "\"," + base + "}")).andExpect(status().isBadRequest());
        }
        mvc.perform(post("/api/manager/employees").header("Authorization", m).contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"a@t.com\",\"role\":\"KITCHEN\",\"fullName\":\"X\",\"branchId\":1,\"password\":\"short\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/manager/employees").header("Authorization", m).contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + UUID.randomUUID() + "@t.com\",\"role\":\"KITCHEN\",\"fullName\":\"X\",\"branchId\":999,\"password\":\"long-enough-1\"}")).andExpect(status().isNotFound());
        mvc.perform(post("/api/manager/employees").header("Authorization", m).contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"KITCHEN@dinecentral.local\",\"role\":\"KITCHEN\"," + base + "}")).andExpect(status().isConflict());
    }

    @Test
    void employeesCannotUseManagerTools() throws Exception {
        Emp cook = newEmployee("KITCHEN", 1);
        mvc.perform(get("/api/manager/employees").header("Authorization", cook.token())).andExpect(status().isForbidden());
        mvc.perform(post("/api/manager/shifts").header("Authorization", cook.token()).contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isForbidden());
    }

    @Test
    void deactivatingAnEmployeeBlocksLoginAndClosesTheirOpenSession() throws Exception {
        Emp cook = newEmployee("KITCHEN", 1);
        act(cook.token(), "/api/me/clock/in", 200);

        mvc.perform(patch("/api/manager/employees/" + cook.id()).header("Authorization", manager()).contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.active", is(false))).andExpect(jsonPath("$.clockedIn", is(false)));

        assertThat(loginToken(cook.email(), "first-pass-123")).isNull(); // same generic 401 as a wrong password
        mvc.perform(patch("/api/manager/employees/" + cook.id()).header("Authorization", manager()).contentType(MediaType.APPLICATION_JSON).content("{\"active\":true}")).andExpect(status().isOk());
        assertThat(loginToken(cook.email(), "first-pass-123")).isNotNull();
    }

    @Test
    void managersCannotEditCustomersOrManagersThroughTheEmployeeScreen() throws Exception {
        long managerId = json.readTree(mvc.perform(get("/api/auth/me").header("Authorization", manager())).andReturn().getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(patch("/api/manager/employees/" + managerId).header("Authorization", manager()).contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                .andExpect(status().isNotFound());
    }

    // ---------------- shifts and attendance ----------------

    private String shiftBody(long userId, Instant start, Instant end) {
        return "{\"userId\":" + userId + ",\"startsAt\":\"" + start + "\",\"endsAt\":\"" + end + "\",\"note\":\"Dinner service\"}";
    }

    @Test
    void shiftsAreValidatedListedAndSeenByTheEmployee() throws Exception {
        Emp cook = newEmployee("KITCHEN", 1);
        String m = manager();
        Instant tomorrow = Instant.now().plusSeconds(86_400).truncatedTo(java.time.temporal.ChronoUnit.HOURS);

        String created = mvc.perform(post("/api/manager/shifts").header("Authorization", m).contentType(MediaType.APPLICATION_JSON)
                .content(shiftBody(cook.id(), tomorrow, tomorrow.plusSeconds(8 * 3600)))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.branchId", is(1))).andReturn().getResponse().getContentAsString();
        long shiftId = json.readTree(created).get("id").asLong();

        mvc.perform(post("/api/manager/shifts").header("Authorization", m).contentType(MediaType.APPLICATION_JSON)
                .content(shiftBody(cook.id(), tomorrow.plusSeconds(3600), tomorrow.plusSeconds(4 * 3600)))).andExpect(status().isConflict());   // overlaps
        mvc.perform(post("/api/manager/shifts").header("Authorization", m).contentType(MediaType.APPLICATION_JSON)
                .content(shiftBody(cook.id(), tomorrow.plusSeconds(9 * 3600), tomorrow.plusSeconds(9 * 3600)))).andExpect(status().isBadRequest()); // zero length
        mvc.perform(post("/api/manager/shifts").header("Authorization", m).contentType(MediaType.APPLICATION_JSON)
                .content(shiftBody(999_999, tomorrow, tomorrow.plusSeconds(3600)))).andExpect(status().isNotFound());

        mvc.perform(get("/api/me/shifts").header("Authorization", cook.token()))
                .andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].note", is("Dinner service")));
        LocalDate day = tomorrow.atZone(ZoneOffset.UTC).toLocalDate();
        mvc.perform(get("/api/manager/shifts").param("branchId", "1").param("from", day.toString()).param("to", day.toString()).header("Authorization", m))
                .andExpect(jsonPath("$[?(@.id == " + shiftId + ")].fullName").value("Test KITCHEN"));

        mvc.perform(delete("/api/manager/shifts/" + shiftId).header("Authorization", m)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/manager/shifts/" + shiftId).header("Authorization", m)).andExpect(status().isNotFound());
        mvc.perform(get("/api/me/shifts").header("Authorization", cook.token())).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void theAttendanceReportShowsWhoWorkedAndWhoIsStillIn() throws Exception {
        Emp cook = newEmployee("KITCHEN", 2), waiter = newEmployee("STAFF", 2);
        act(cook.token(), "/api/me/clock/in", 200);
        act(waiter.token(), "/api/me/clock/in", 200);
        Thread.sleep(1100);
        act(waiter.token(), "/api/me/clock/out", 200);

        String body = mvc.perform(get("/api/manager/attendance").param("branchId", "2").header("Authorization", manager()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        JsonNode report = json.readTree(body);
        assertThat(report.get("stillClockedIn").asInt()).isGreaterThanOrEqualTo(1);
        boolean cookOpen = false, waiterClosed = false;
        for (JsonNode row : report.get("rows")) {
            if (row.get("userId").asLong() == cook.id()) cookOpen = row.get("open").asBoolean();
            if (row.get("userId").asLong() == waiter.id()) waiterClosed = !row.get("open").asBoolean() && !row.get("clockOut").isNull();
        }
        assertThat(cookOpen).isTrue();
        assertThat(waiterClosed).isTrue();
        mvc.perform(get("/api/manager/attendance").param("branchId", "2").param("date", "2001-01-01").header("Authorization", manager()))
                .andExpect(jsonPath("$.rows", hasSize(0))).andExpect(jsonPath("$.totalMinutes", is(0)));
    }
}

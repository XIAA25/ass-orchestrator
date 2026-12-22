package com.ass.integrationtests;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ass.dinner.DinnerService;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** The dinner poll over HTTP: voting, ordering, closed, and what each refuses. */
class DinnerIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private DinnerService dinnerService;

    private Cookie admin;
    private Player ann;
    private Player bob;
    private long pizza;
    private long sushi;
    private long thai;

    @BeforeEach
    void threeRestaurants() throws Exception {
        admin = adminAccessCookie();
        ann = player("ann");
        bob = player("bob");
        pizza = restaurant("Pizza");
        sushi = restaurant("Sushi");
        thai = restaurant("Thai");
        // Short phases: an access token only lasts 15 minutes of the test clock.
        settings(4, 6).andExpect(status().isOk());
    }

    @Test
    void aWholeDinnerFromVotingToTheClosedOrderList() throws Exception {
        dinner(ann.cookie()).andExpect(jsonPath("$.poll").isEmpty());
        admin("start").andExpect(status().isNoContent());
        dinner(ann.cookie())
                .andExpect(jsonPath("$.poll.phase").value("VOTING"))
                .andExpect(jsonPath("$.poll.options[*].name", contains("Pizza", "Sushi", "Thai")))
                .andExpect(jsonPath("$.poll.participants", empty()));

        vote(ann, sushi, thai, pizza).andExpect(status().isNoContent());
        vote(bob, sushi).andExpect(status().isNoContent());
        dinner(ann.cookie())
                .andExpect(jsonPath("$.poll.options[*].name", contains("Sushi", "Thai", "Pizza")))
                .andExpect(jsonPath("$.poll.options[*].points", contains(6, 2, 1)))
                .andExpect(jsonPath("$.poll.participants[0].username").value("ann"))
                .andExpect(
                        jsonPath("$.poll.participants[0].choiceIds", contains((int) sushi, (int) thai, (int) pizza)));

        pass(Duration.ofMinutes(4));
        dinner(ann.cookie())
                .andExpect(jsonPath("$.poll.phase").value("ORDERING"))
                .andExpect(jsonPath("$.poll.options[?(@.shortlisted==true)].name", contains("Sushi", "Thai")));
        order(ann, sushi, "  8 salmon maki ").andExpect(status().isNoContent());

        pass(Duration.ofMinutes(5));
        dinner(ann.cookie()).andExpect(jsonPath("$.poll.phase").value("ORDERING"));
        pass(Duration.ofMinutes(1));
        dinner(ann.cookie())
                .andExpect(jsonPath("$.poll.phase").value("CLOSED"))
                .andExpect(jsonPath("$.poll.participants[0].orderRestaurantId").value(sushi))
                .andExpect(jsonPath("$.poll.participants[0].orderText").value("8 salmon maki"));
        refused(order(ann, sushi, "one more"), 409, "The dinner poll is closed");
    }

    @Test
    void ordersStayOpenAfterEveryoneOrderedAndCanBeChanged() throws Exception {
        orderingWithSushiAndThai();
        order(ann, sushi, "maki").andExpect(status().isNoContent());
        order(ann, thai, "curry").andExpect(status().isNoContent());

        dinner(ann.cookie())
                .andExpect(jsonPath("$.poll.phase").value("ORDERING"))
                .andExpect(jsonPath("$.poll.participants", hasSize(1)))
                .andExpect(jsonPath("$.poll.participants[0].orderText").value("curry"));
    }

    @Test
    void someoneWhoMissedTheVoteCanOrder() throws Exception {
        orderingWithSushiAndThai();
        order(bob, thai, "curry").andExpect(status().isNoContent());

        dinner(bob.cookie())
                .andExpect(jsonPath("$.poll.participants[1].username").value("bob"))
                .andExpect(jsonPath("$.poll.participants[1].choiceIds", empty()))
                .andExpect(jsonPath("$.poll.participants[1].orderText").value("curry"));
    }

    @Test
    void wantingNoFoodCanBeUndoneInBothPhases() throws Exception {
        admin("start");
        vote(ann, sushi, thai);
        optOut(ann).andExpect(status().isNoContent());
        // While voting it takes the vote back.
        dinner(ann.cookie())
                .andExpect(jsonPath("$.poll.participants[0].optedOut").value(true))
                .andExpect(jsonPath("$.poll.options[0].points").value(0));
        vote(ann, sushi, thai);
        dinner(ann.cookie())
                .andExpect(jsonPath("$.poll.participants[0].optedOut").value(false));

        admin("close-voting");
        order(ann, sushi, "maki");
        optOut(ann).andExpect(status().isNoContent());
        // While ordering it takes the order back; the vote already counted.
        dinner(ann.cookie())
                .andExpect(jsonPath("$.poll.participants[0].optedOut").value(true))
                .andExpect(jsonPath("$.poll.participants[0].orderText").isEmpty())
                .andExpect(jsonPath("$.poll.options[0].points").value(3));
        order(ann, sushi, "maki after all");
        dinner(ann.cookie())
                .andExpect(jsonPath("$.poll.participants[0].optedOut").value(false))
                .andExpect(jsonPath("$.poll.participants[0].orderText").value("maki after all"));
    }

    @Test
    void endingVotingEarlyGivesOrderingItsFullTimeFromThen() throws Exception {
        admin("start");
        vote(ann, sushi);
        mutableClock.advance(Duration.ofMinutes(1));
        admin("close-voting").andExpect(status().isNoContent());
        // A double tap must not end ordering too.
        refused(admin("close-voting"), 409, "Voting is already closed");

        pass(Duration.ofMinutes(5));
        dinner(ann.cookie()).andExpect(jsonPath("$.poll.phase").value("ORDERING"));
        pass(Duration.ofMinutes(1));
        dinner(ann.cookie()).andExpect(jsonPath("$.poll.phase").value("CLOSED"));
    }

    @Test
    void aPollNobodyVotedInSkipsOrdering() throws Exception {
        admin("start");
        optOut(ann);
        pass(Duration.ofMinutes(4));

        dinner(ann.cookie())
                .andExpect(jsonPath("$.poll.phase").value("CLOSED"))
                .andExpect(jsonPath("$.poll.options[?(@.shortlisted==true)]", empty()));
    }

    @Test
    void afterALongOutageThePollEndsInsteadOfOpeningOrdering() throws Exception {
        admin("start");
        vote(ann, sushi);
        pass(Duration.ofMinutes(10));

        dinner(ann.cookie())
                .andExpect(jsonPath("$.poll.phase").value("CLOSED"))
                .andExpect(jsonPath("$.poll.options[0].shortlisted").value(true));
    }

    @Test
    void votesAndOrdersAreChecked() throws Exception {
        refused(vote(ann, sushi), 409, "The dinner poll is closed");
        long burgers = restaurant("Burgers");
        switchOff(burgers, "Burgers");
        admin("start");
        refused(vote(ann), 400, "Choose one to three restaurants");
        refused(vote(ann, sushi, sushi), 400, "Choose each restaurant only once");
        refused(vote(ann, burgers), 400, "That restaurant is not part of this poll");
        refused(vote(ann, sushi, thai, pizza, burgers), 400, "Choose one to three restaurants");
        refused(order(ann, sushi, "maki"), 409, "Ordering has not started yet");
        perform(put("/api/dinner/vote"), ann.cookie(), "{\"restaurantIds\":[null]}")
                .andExpect(status().isBadRequest());

        vote(ann, sushi, thai);
        admin("close-voting");
        refused(vote(ann, sushi), 409, "Voting is closed");
        refused(order(ann, pizza, "margherita"), 400, "You can only order from a shortlisted restaurant");
        refused(order(ann, sushi, "  "), 400, "Your order must be 1 to 500 characters");
        refused(order(ann, sushi, "x".repeat(501)), 400, "Your order must be 1 to 500 characters");
        order(ann, sushi, "x".repeat(500)).andExpect(status().isNoContent());
    }

    @Test
    void onePollAtATimeAndTheLastOneIsKept() throws Exception {
        admin("start");
        refused(admin("start"), 409, "A dinner poll is already running");
        vote(ann, sushi);
        admin("close-voting");
        refused(admin("start"), 409, "A dinner poll is already running");
        order(ann, sushi, "maki");
        admin("close-ordering").andExpect(status().isNoContent());
        refused(admin("close-ordering"), 409, "Ordering is not open");

        admin("start").andExpect(status().isNoContent());
        dinner(ann.cookie())
                .andExpect(jsonPath("$.poll.phase").value("VOTING"))
                .andExpect(jsonPath("$.poll.participants", empty()));
        assertThat(jdbcTemplate.queryForObject("SELECT order_text FROM dinner_response", String.class))
                .isEqualTo("maki");
    }

    @Test
    void aHiddenPollIsOnlyThereForTheAdmin() throws Exception {
        refused(hide(true), 409, "There is no dinner poll");
        admin("start");
        hide(true).andExpect(status().isNoContent());

        dinner(ann.cookie()).andExpect(jsonPath("$.poll").isEmpty());
        refused(vote(ann, sushi), 409, "The dinner poll is closed");
        dinner(admin)
                .andExpect(jsonPath("$.poll.phase").value("VOTING"))
                .andExpect(jsonPath("$.poll.hidden").value(true));

        hide(false);
        vote(ann, sushi).andExpect(status().isNoContent());
    }

    @Test
    void aBannedPlayersVoteAndOrderNoLongerCount() throws Exception {
        admin("start");
        vote(ann, sushi);
        vote(bob, pizza);
        perform(post("/api/admin/users/" + bob.id() + "/ban"), admin, null).andExpect(status().is2xxSuccessful());
        admin("close-voting");

        dinner(ann.cookie())
                .andExpect(jsonPath("$.poll.participants[*].username", contains("ann")))
                .andExpect(jsonPath("$.poll.options[?(@.shortlisted==true)].name", contains("Sushi")));
    }

    @Test
    void restaurantsAreCheckedAndSwitchingOneOffLeavesARunningPollAlone() throws Exception {
        refused(createRestaurant("\" pizza \"", "null"), 409, "A restaurant named 'pizza' already exists");
        refused(createRestaurant("\"  \"", "null"), 400, "The restaurant's name must be 1 to 80 characters");
        for (String link :
                List.of("javascript:alert(1)", "maps.example", "ftp://maps.example/x", "https://", "not a link")) {
            refused(
                    createRestaurant("\"Kebab\"", "\"" + link + "\""),
                    400,
                    "The map link must be a web address (https://...) of at most 500 characters");
        }
        createRestaurant("\"Kebab\"", "\" https://maps.example/?q=Kebab%27s+place \"")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mapsUrl").value("https://maps.example/?q=Kebab%27s+place"))
                .andExpect(jsonPath("$.enabled").value(true));
        perform(put("/api/admin/restaurants/999999"), admin, "{\"name\":\"Nope\",\"enabled\":true}")
                .andExpect(status().isNotFound());

        admin("start");
        switchOff(thai, "Thai");
        vote(ann, thai).andExpect(status().isNoContent());
        admin("close-voting");
        admin("close-ordering");
        admin("start");
        dinner(ann.cookie()).andExpect(jsonPath("$.poll.options[*].name", contains("Kebab", "Pizza", "Sushi")));
    }

    @Test
    void aPollNeedsARestaurant() throws Exception {
        switchOff(pizza, "Pizza");
        switchOff(sushi, "Sushi");
        switchOff(thai, "Thai");
        refused(admin("start"), 409, "Add a restaurant first");
    }

    @Test
    void theTimesAreCheckedAndApplyFromTheNextPoll() throws Exception {
        refused(settings(0, 30), 400, "The time to vote must be between 1 and 180 minutes");
        refused(settings(30, 181), 400, "The time to order must be between 1 and 180 minutes");
        admin("start");
        settings(10, 10).andExpect(status().isOk());
        vote(ann, sushi);
        pass(Duration.ofMinutes(4));
        dinner(ann.cookie()).andExpect(jsonPath("$.poll.phase").value("ORDERING"));
    }

    @Test
    void playersCannotRunThePollAndStrangersSeeNothing() throws Exception {
        for (String action : List.of("start", "close-voting", "close-ordering")) {
            perform(post("/api/admin/dinner/" + action), ann.cookie(), null).andExpect(status().isForbidden());
        }
        perform(get("/api/admin/restaurants"), ann.cookie(), null).andExpect(status().isForbidden());
        perform(get("/api/admin/settings/dinner"), ann.cookie(), null).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/dinner")).andExpect(status().isUnauthorized());
    }

    @Test
    void answersSentAtTheSameMomentLeaveOneResponse() throws Exception {
        admin("start");
        List<Callable<Integer>> answers = new ArrayList<>();
        for (int index = 0; index < 8; index++) {
            answers.add(() -> vote(ann, sushi, pizza).andReturn().getResponse().getStatus());
        }
        assertThat(atOnce(answers)).containsOnly(204);
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM dinner_response", Integer.class))
                .isEqualTo(1);

        List<Callable<Integer>> closings = new ArrayList<>();
        for (int index = 0; index < 4; index++) {
            closings.add(() -> admin("close-voting").andReturn().getResponse().getStatus());
        }
        assertThat(atOnce(closings)).containsExactlyInAnyOrder(204, 409, 409, 409);
    }

    @Test
    void lastSeenIsWrittenAtMostOnceAMinute() throws Exception {
        dinner(ann.cookie());
        Object first = lastSeen();
        mutableClock.advance(Duration.ofSeconds(59));
        dinner(ann.cookie());
        assertThat(lastSeen()).isNotNull().isEqualTo(first);
        mutableClock.advance(Duration.ofSeconds(1));
        dinner(ann.cookie());
        assertThat(lastSeen()).isNotEqualTo(first);
    }

    private static List<Integer> atOnce(List<Callable<Integer>> calls) throws Exception {
        List<Integer> statuses = new ArrayList<>();
        try (ExecutorService executorService = Executors.newFixedThreadPool(calls.size())) {
            for (Future<Integer> call : executorService.invokeAll(calls)) {
                statuses.add(call.get());
            }
        }
        return statuses;
    }

    private Object lastSeen() {
        return jdbcTemplate.queryForObject("SELECT last_seen_at FROM app_user WHERE id = ?", Object.class, ann.id());
    }

    private void orderingWithSushiAndThai() throws Exception {
        admin("start");
        vote(ann, sushi, thai);
        admin("close-voting").andExpect(status().isNoContent());
    }

    private void pass(Duration duration) {
        mutableClock.advance(duration);
        dinnerService.endPhaseWhenDue();
    }

    private static void refused(ResultActions result, int status, String detail) throws Exception {
        result.andExpect(status().is(status)).andExpect(jsonPath("$.detail").value(detail));
    }

    private ResultActions dinner(Cookie cookie) throws Exception {
        return perform(get("/api/dinner"), cookie, null).andExpect(status().isOk());
    }

    private ResultActions admin(String action) throws Exception {
        return perform(post("/api/admin/dinner/" + action), admin, null);
    }

    private ResultActions hide(boolean hidden) throws Exception {
        return perform(put("/api/admin/dinner/visibility"), admin, "{\"hidden\":" + hidden + "}");
    }

    private ResultActions vote(Player player, Long... restaurantIds) throws Exception {
        return perform(put("/api/dinner/vote"), player.cookie(), "{\"restaurantIds\":" + List.of(restaurantIds) + "}");
    }

    private ResultActions order(Player player, long restaurantId, String text) throws Exception {
        return perform(
                put("/api/dinner/order"),
                player.cookie(),
                String.format("{\"restaurantId\":%d,\"text\":\"%s\"}", restaurantId, text));
    }

    private ResultActions optOut(Player player) throws Exception {
        return perform(put("/api/dinner/opt-out"), player.cookie(), null);
    }

    private ResultActions settings(int votingMinutes, int orderingMinutes) throws Exception {
        return perform(
                put("/api/admin/settings/dinner"),
                admin,
                String.format("{\"votingMinutes\":%d,\"orderingMinutes\":%d}", votingMinutes, orderingMinutes));
    }

    private ResultActions createRestaurant(String nameJson, String mapsUrlJson) throws Exception {
        return perform(
                post("/api/admin/restaurants"),
                admin,
                String.format("{\"name\":%s,\"mapsUrl\":%s}", nameJson, mapsUrlJson));
    }

    private void switchOff(long id, String name) throws Exception {
        perform(put("/api/admin/restaurants/" + id), admin, String.format("{\"name\":\"%s\",\"enabled\":false}", name))
                .andExpect(status().isOk());
    }

    private long restaurant(String name) throws Exception {
        String created = createRestaurant("\"" + name + "\"", "null")
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return ((Number) JsonPath.read(created, "$.id")).longValue();
    }

    private ResultActions perform(MockHttpServletRequestBuilder request, Cookie cookie, String json) throws Exception {
        request.cookie(cookie);
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mockMvc.perform(request);
    }

    private Player player(String username) throws Exception {
        MockHttpServletResponse registration = registerPlayer(username, "player-password");
        return new Player(registeredPlayerId(registration), registration.getCookie("access_token"));
    }

    private record Player(long id, Cookie cookie) {}
}

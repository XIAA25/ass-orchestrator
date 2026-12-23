package com.ass.integrationtests;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ass.facades.AchievementFacade;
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

/** Who voted first in a dinner poll, and what that unlocks (achievements spec, A-D1). */
class FirstDinnerVoterIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private AchievementFacade achievementFacade;

    private Cookie admin;
    private Player ann;
    private Player bob;
    private long pizza;

    private record Player(long id, Cookie cookie) {}

    @BeforeEach
    void createPlayersAndRestaurant() throws Exception {
        admin = adminAccessCookie();
        ann = player("ann");
        bob = player("bob");
        String restaurant = perform(post("/api/admin/restaurants"), admin, "{\"name\":\"Pizza\"}")
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        pizza = ((Number) JsonPath.read(restaurant, "$.id")).longValue();
    }

    @Test
    void theFirstVoteOfEachPollCountsWhateverHappensToItLater() throws Exception {
        createRule(false);
        admin("start");
        // Answering "no food" is not voting.
        perform(put("/api/dinner/opt-out"), ann.cookie(), null).andExpect(status().isNoContent());
        vote(bob);
        await().atMost(Duration.ofSeconds(5)).until(() -> unlocksOf(bob) == 1);
        perform(put("/api/dinner/opt-out"), bob.cookie(), null).andExpect(status().isNoContent());
        vote(ann);
        vote(bob);
        admin("close-voting");
        admin("close-ordering");

        mine(bob)
                .andExpect(jsonPath("$.balance").value(100))
                .andExpect(jsonPath("$.achievements[0].value").value(1));
        mine(ann).andExpect(jsonPath("$.achievements[0].value").value(0));

        admin("start");
        vote(bob);
        await().atMost(Duration.ofSeconds(5)).until(() -> unlocksOf(bob) == 2);
        mine(bob).andExpect(jsonPath("$.balance").value(300));
    }

    @Test
    void ofVotesAtTheSameMomentOneIsFirst() throws Exception {
        createRule(false);
        admin("start");
        List<Callable<Integer>> votes = new ArrayList<>();
        for (int index = 0; index < 4; index++) {
            votes.add(() -> vote(ann).andReturn().getResponse().getStatus());
            votes.add(() -> vote(bob).andReturn().getResponse().getStatus());
        }
        try (ExecutorService executorService = Executors.newFixedThreadPool(votes.size())) {
            for (Future<Integer> vote : executorService.invokeAll(votes)) {
                assertThat(vote.get()).isEqualTo(204);
            }
        }

        achievementFacade.checkPlayers(List.of(ann.id(), bob.id()));

        assertThat(unlocksOf(ann) + unlocksOf(bob)).isEqualTo(1);
    }

    @Test
    void aVoteWithoutTheMetaGameCountsOnceItIsOn() throws Exception {
        createRule(false);
        metaGame(ann, false);
        admin("start");
        vote(ann);
        achievementFacade.checkPlayers(List.of(ann.id()));
        assertThat(unlocksOf(ann)).isZero();

        metaGame(ann, true);

        assertThat(unlocksOf(ann)).isEqualTo(1);
    }

    @Test
    void oneThatResetsOnlyCountsVotesSinceThePrestige() throws Exception {
        createRule(true);
        jdbcTemplate.update("UPDATE achievement_settings SET prestige_threshold = 1");
        admin("start");
        vote(ann);
        perform(post("/api/achievements/prestige"), ann.cookie(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.achievements[*].value", contains(0)));
        admin("close-voting");
        admin("close-ordering");
        mutableClock.advance(Duration.ofMinutes(1));

        admin("start");
        vote(ann);

        mine(ann).andExpect(jsonPath("$.achievements[*].value", contains(1)));
    }

    /** First votes reach 1 / 2. */
    private void createRule(boolean resets) throws Exception {
        perform(
                        post("/api/admin/achievements"),
                        admin,
                        String.format(
                                "{\"name\":\"Hungry\",\"statistic\":\"FIRST_DINNER_VOTER\","
                                        + "\"resetsAfterPrestige\":%b,\"secret\":false,\"levels\":"
                                        + "[{\"threshold\":1,\"reward\":100},{\"threshold\":2,\"reward\":200}]}",
                                resets))
                .andExpect(status().isCreated());
    }

    private void admin(String action) throws Exception {
        perform(post("/api/admin/dinner/" + action), admin, null).andExpect(status().isNoContent());
    }

    private ResultActions vote(Player player) throws Exception {
        return perform(put("/api/dinner/vote"), player.cookie(), "{\"restaurantIds\":[" + pizza + "]}")
                .andExpect(status().isNoContent());
    }

    private Player player(String username) throws Exception {
        MockHttpServletResponse registration = registerPlayer(username, "player-password");
        return new Player(registeredPlayerId(registration), registration.getCookie("access_token"));
    }

    private void metaGame(Player player, boolean on) throws Exception {
        perform(put("/api/users/me/meta-game"), player.cookie(), "{\"metaGameOptIn\":" + on + "}")
                .andExpect(status().isNoContent());
    }

    private ResultActions mine(Player player) throws Exception {
        return perform(get("/api/achievements"), player.cookie(), null).andExpect(status().isOk());
    }

    private int unlocksOf(Player player) {
        return jdbcTemplate.queryForObject(
                "SELECT count(*) FROM achievement_unlock WHERE user_id = ?", Integer.class, player.id());
    }

    private ResultActions perform(MockHttpServletRequestBuilder request, Cookie cookie, String json) throws Exception {
        request.cookie(cookie);
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mockMvc.perform(request);
    }
}

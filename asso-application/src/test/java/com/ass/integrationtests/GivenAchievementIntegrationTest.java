package com.ass.integrationtests;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ass.facades.AchievementFacade;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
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

/** Achievements the admin gives by hand (achievements spec, A-D11). */
class GivenAchievementIntegrationTest extends AbstractIntegrationTest {

    private static final String RULES = "/api/admin/achievements";
    private static final String ONE_LEVEL = "[{\"threshold\":1,\"reward\":500}]";

    @Autowired
    private AchievementFacade achievementFacade;

    private Cookie admin;
    private Player alice;
    private Player bob;

    private record Player(long id, Cookie cookie) {}

    @BeforeEach
    void createPlayers() throws Exception {
        admin = adminAccessCookie();
        alice = player("alice");
        bob = player("bob");
    }

    @Test
    void givingItUnlocksAndPaysOncePerPlayer() throws Exception {
        long id = createRule(false);
        candidates(id).andExpect(jsonPath("$[*].username", hasItem("alice")));

        give(id, alice.id()).andExpect(status().isNoContent());
        give(id, alice.id())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("alice already has this achievement"));

        assertThat(unlocksOf(alice)).isEqualTo(1);
        mine(alice)
                .andExpect(jsonPath("$.balance").value(500))
                .andExpect(jsonPath("$.achievements[0].levels[0].unlockedAt").isNotEmpty());
        candidates(id)
                .andExpect(jsonPath("$[*].username", not(hasItem("alice"))))
                .andExpect(jsonPath("$[*].username", hasItem("bob")));
        perform(get("/api/achievements/leaderboard"), bob.cookie(), null)
                .andExpect(jsonPath("$[*].username", contains("alice")));
    }

    @Test
    void nobodyUnlocksItByThemselves() throws Exception {
        createRule(false);

        achievementFacade.checkPlayers(List.of(alice.id(), bob.id()));

        assertThat(unlocksOf(alice) + unlocksOf(bob)).isZero();
        mine(alice)
                .andExpect(jsonPath("$.achievements[0].statistic").value("GIVEN_BY_ADMIN"))
                .andExpect(jsonPath("$.achievements[0].value").value(0));
    }

    @Test
    void givingItAtTheSameMomentPaysOnce() throws Exception {
        long id = createRule(false);
        List<Callable<Integer>> gifts = new ArrayList<>();
        for (int index = 0; index < 8; index++) {
            gifts.add(() -> give(id, alice.id()).andReturn().getResponse().getStatus());
        }
        List<Integer> statuses = new ArrayList<>();
        try (ExecutorService executorService = Executors.newFixedThreadPool(gifts.size())) {
            for (Future<Integer> gift : executorService.invokeAll(gifts)) {
                statuses.add(gift.get());
            }
        }

        assertThat(statuses).containsExactlyInAnyOrder(204, 409, 409, 409, 409, 409, 409, 409);
        mine(alice).andExpect(jsonPath("$.balance").value(500));
    }

    @Test
    void onlyPlayersWhoTakePartCanGetIt() throws Exception {
        long id = createRule(false);
        metaGame(alice, false);
        perform(post("/api/admin/users/" + bob.id() + "/ban"), admin, null).andExpect(status().isOk());

        candidates(id).andExpect(jsonPath("$[?(@.role=='PLAYER')]").isEmpty());
        give(id, alice.id())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("alice is banned or has the meta-game off"));
        give(id, bob.id()).andExpect(status().isConflict());
        give(id, 999_999).andExpect(status().isNotFound());
        perform(post(RULES + "/" + id + "/give"), admin, "{}").andExpect(status().isBadRequest());
    }

    @Test
    void oneThatIsOffOrUnlocksByItselfCannotBeGiven() throws Exception {
        long off = createRule(false);
        perform(put(RULES + "/" + off), admin, rule("GIVEN_BY_ADMIN", false, false, ONE_LEVEL, ",\"enabled\":false"))
                .andExpect(status().isOk());
        long prestiges = id(perform(post(RULES), admin, rule("TIMES_PRESTIGED", false, false, ONE_LEVEL, "")));

        give(off, alice.id())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("This achievement is off. Switch it on first"));
        candidates(off).andExpect(status().isConflict());
        give(prestiges, alice.id())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Players unlock this achievement themselves"));
        give(999_999, alice.id()).andExpect(status().isNotFound());
        assertThat(unlocksOf(alice)).isZero();
    }

    @Test
    void itHasOneLevelAndIsPermanent() throws Exception {
        String twoLevels = "[{\"threshold\":1,\"reward\":100},{\"threshold\":2,\"reward\":200}]";
        for (String levels : List.of(twoLevels, "[{\"threshold\":2,\"reward\":100}]", "[]")) {
            perform(post(RULES), admin, rule("GIVEN_BY_ADMIN", false, false, levels, ""))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail")
                            .value("An achievement you give by hand has one level, which reaches 1"));
        }
        perform(post(RULES), admin, rule("GIVEN_BY_ADMIN", true, false, ONE_LEVEL, ""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void aSecretOneStaysSecretForTheOthers() throws Exception {
        long id = createRule(true);
        mine(bob).andExpect(jsonPath("$.secretsLeft").value(1));

        give(id, alice.id()).andExpect(status().isNoContent());

        mine(alice).andExpect(jsonPath("$.achievements[*].name", contains("Champion")));
        perform(get("/api/achievements/players/" + alice.id()), bob.cookie(), null)
                .andExpect(jsonPath("$.achievements").isEmpty())
                .andExpect(jsonPath("$.hiddenSecrets").value(1));
    }

    @Test
    void onlyAdminsGive() throws Exception {
        long id = createRule(false);

        perform(post(RULES + "/" + id + "/give"), alice.cookie(), "{\"userId\":" + alice.id() + "}")
                .andExpect(status().isForbidden());
        perform(get(RULES + "/" + id + "/candidates"), alice.cookie(), null).andExpect(status().isForbidden());
    }

    private static String rule(String statistic, boolean resets, boolean secret, String levels, String more) {
        return String.format(
                "{\"name\":\"Champion\",\"statistic\":\"%s\",\"resetsAfterPrestige\":%b,\"secret\":%b,"
                        + "\"levels\":%s%s}",
                statistic, resets, secret, levels, more);
    }

    private long createRule(boolean secret) throws Exception {
        return id(perform(post(RULES), admin, rule("GIVEN_BY_ADMIN", false, secret, ONE_LEVEL, "")));
    }

    private static long id(ResultActions created) throws Exception {
        String body = created.andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private ResultActions candidates(long ruleId) throws Exception {
        return perform(get(RULES + "/" + ruleId + "/candidates"), admin, null);
    }

    private ResultActions give(long ruleId, long userId) throws Exception {
        return perform(post(RULES + "/" + ruleId + "/give"), admin, "{\"userId\":" + userId + "}");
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

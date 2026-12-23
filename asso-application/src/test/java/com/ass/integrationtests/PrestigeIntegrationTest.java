package com.ass.integrationtests;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ass.domain.queue.ActivityBuilder;
import com.ass.exceptions.PrestigeNotAvailableException;
import com.ass.facades.AchievementFacade;
import com.ass.facades.QueueFacade;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.sql.Timestamp;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.ResultActions;

/** Repeatable achievements, prestiging and its settings (achievements spec, A-D2 and A-D4). */
class PrestigeIntegrationTest extends AbstractIntegrationTest {

    private static final String RULES = "/api/admin/achievements";
    private static final String SETTINGS = "/api/admin/settings/achievements";
    private static final String ONE_THREE = "[{\"threshold\":1,\"reward\":100},{\"threshold\":3,\"reward\":300}]";

    @Autowired
    private AchievementFacade achievementFacade;

    @Autowired
    private QueueFacade queueFacade;

    private Cookie admin;
    private Cookie player;
    private long playerId;
    private long maimai;
    private long chunithm;

    @BeforeEach
    void createPlayerAndActivities() throws Exception {
        admin = adminAccessCookie();
        MockHttpServletResponse registration = registerPlayer("test-player", "player-password");
        player = registration.getCookie("access_token");
        playerId = registeredPlayerId(registration);
        maimai = createActivity("maimai");
        chunithm = createActivity("CHUNITHM");
    }

    @Test
    void prestigingPaysAndResetsOnlyTheRepeatableAchievements() throws Exception {
        saveSettings(2, 500);
        createRule("Regular", "CYCLES", "\"ANY_ACTIVITY\"", true, ONE_THREE);
        createRule("Veteran", "CYCLES", "\"ALL_ACTIVITIES\"", false, ONE_THREE);
        plays(maimai, 3);
        achievementFacade.checkPlayers(List.of(playerId));
        myAchievements()
                .andExpect(jsonPath("$.balance").value(800))
                .andExpect(jsonPath("$.prestige.unlocksThisRun").value(2))
                .andExpect(jsonPath("$.prestige.threshold").value(2))
                .andExpect(jsonPath("$.prestige.reward").value(500))
                .andExpect(jsonPath("$.prestige.timesPrestiged").value(0));

        prestige()
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(1300))
                .andExpect(jsonPath("$.prestige.unlocksThisRun").value(0))
                .andExpect(jsonPath("$.prestige.timesPrestiged").value(1))
                // Regular on CHUNITHM and maimai start over; Veteran stays.
                .andExpect(jsonPath("$.achievements[*].resetsAfterPrestige", contains(true, true, false)))
                .andExpect(jsonPath("$.achievements[*].value", contains(0, 0, 3)))
                .andExpect(jsonPath("$.achievements[1].levels[0].unlockedAt").value((Object) null))
                .andExpect(jsonPath("$.achievements[2].levels[1].unlockedAt").value(notNullValue()));
    }

    @Test
    void theNextRunCountsOnlyNewCyclesAndPaysAgain() throws Exception {
        saveSettings(1, 500);
        createRule("Regular", "CYCLES", "\"ONE_ACTIVITY\",\"activityId\":" + maimai, true, ONE_THREE);
        plays(maimai, 2);
        prestige().andExpect(status().isOk());
        mutableClock.advance(Duration.ofMinutes(1));
        achievementFacade.checkPlayers(List.of(playerId));
        assertThat(count("achievement_unlock")).isEqualTo(1);

        plays(maimai, 1);
        achievementFacade.checkPlayers(List.of(playerId));
        achievementFacade.checkPlayers(List.of(playerId));

        // 100 in each run, and 500 for the prestige.
        myAchievements()
                .andExpect(jsonPath("$.balance").value(700))
                .andExpect(jsonPath("$.achievements[0].value").value(1));
        assertThat(jdbcTemplate.queryForList("SELECT run FROM achievement_unlock ORDER BY id", Integer.class))
                .containsExactly(0, 1);
    }

    @Test
    void whatTheRunStillHadToUnlockIsPaidBeforeItEnds() throws Exception {
        saveSettings(1, 500);
        createRule("Regular", "CYCLES", "\"ANY_ACTIVITY\"", true, ONE_THREE);
        // Finished, but not checked yet.
        plays(maimai, 3);

        prestige().andExpect(status().isOk()).andExpect(jsonPath("$.balance").value(900));
    }

    @Test
    void tooEarlyIsRefusedAndChangesNothing() throws Exception {
        createRule("Regular", "CYCLES", "\"ANY_ACTIVITY\"", true, ONE_THREE);
        createRule("Veteran", "CYCLES", "\"ALL_ACTIVITIES\"", false, ONE_THREE);
        plays(maimai, 3);
        achievementFacade.checkPlayers(List.of(playerId));

        // Permanent achievements don't count towards it.
        prestige()
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail")
                        .value("You can prestige after unlocking 8 repeatable achievements. You have 2 in this run"));

        assertThat(count("achievement_prestige")).isZero();
        myAchievements().andExpect(jsonPath("$.balance").value(800));
    }

    @Test
    void simultaneousPrestigesCountOnce() throws Exception {
        saveSettings(1, 500);
        createRule("Regular", "CYCLES", "\"ANY_ACTIVITY\"", true, ONE_THREE);
        plays(maimai, 1);
        int attempts = 8;
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(attempts)) {
            for (int attempt = 0; attempt < attempts; attempt++) {
                results.add(executor.submit(() -> {
                    start.await();
                    try {
                        achievementFacade.prestige(playerId);
                        return true;
                    } catch (PrestigeNotAvailableException refused) {
                        return false;
                    }
                }));
            }
            start.countDown();
            int succeeded = 0;
            for (Future<Boolean> result : results) {
                succeeded += result.get() ? 1 : 0;
            }
            assertThat(succeeded).isEqualTo(1);
        }

        assertThat(count("achievement_prestige")).isEqualTo(1);
        myAchievements().andExpect(jsonPath("$.balance").value(600));
    }

    @Test
    void timesPrestigedUnlocksWithThePrestigeAndIsAlwaysPermanent() throws Exception {
        saveSettings(1, 500);
        createRule("Regular", "CYCLES", "\"ANY_ACTIVITY\"", true, ONE_THREE);
        createRule("Reborn", "TIMES_PRESTIGED", "null", false, "[{\"threshold\":1,\"reward\":50}]");
        plays(maimai, 1);

        prestige().andExpect(status().isOk()).andExpect(jsonPath("$.balance").value(650));

        save("Again", "TIMES_PRESTIGED", "null", true, ONE_THREE)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("This statistic can't reset after a prestige"));
    }

    @Test
    void onceSomebodyHasItItCannotBecomePermanentEvenAfterTheirPrestige() throws Exception {
        saveSettings(1, 500);
        long id = createRule("Regular", "CYCLES", "\"ANY_ACTIVITY\"", true, ONE_THREE);
        plays(maimai, 1);
        prestige().andExpect(status().isOk());

        mockMvc.perform(put(RULES + "/" + id)
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rule("Regular", "CYCLES", "\"ANY_ACTIVITY\"", false, ONE_THREE)
                                .replaceFirst("}$", ",\"enabled\":true}")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("what it counts can't change")));
    }

    @Test
    void theSettingsSayHowManyRepeatableAchievementsARunOffers() throws Exception {
        createRule("Regular", "CYCLES", "\"ANY_ACTIVITY\"", true, ONE_THREE);
        createRule("Explorer", "DIFFERENT_ACTIVITIES", "null", true, ONE_THREE);
        createRule("Veteran", "CYCLES", "\"ANY_ACTIVITY\"", false, ONE_THREE);

        // Two levels on each of two activities, and Explorer's two.
        mockMvc.perform(get(SETTINGS).cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.prestigeThreshold").value(8))
                .andExpect(jsonPath("$.prestigeReward").value(500))
                .andExpect(jsonPath("$.offeredPerRun").value(6));

        queueFacade.updateActivity(
                chunithm,
                ActivityBuilder.builder(queueFacade.getActivity(chunithm))
                        .enabled(false)
                        .build());

        mockMvc.perform(get(SETTINGS).cookie(admin))
                .andExpect(jsonPath("$.offeredPerRun").value(4));
    }

    @Test
    void settingsOutOfRangeAreRefusedAndOnlyAnAdminChangesThem() throws Exception {
        for (String settings : List.of(settings(0, 500), settings(1001, 500), settings(8, 0), settings(8, 1_000_001))) {
            putSettings(admin, settings).andExpect(status().isBadRequest());
        }
        putSettings(admin, "{\"prestigeThreshold\":8}").andExpect(status().isBadRequest());
        putSettings(player, settings(1, 500)).andExpect(status().isForbidden());
        mockMvc.perform(get(SETTINGS).cookie(player)).andExpect(status().isForbidden());

        mockMvc.perform(get(SETTINGS).cookie(admin))
                .andExpect(jsonPath("$.prestigeThreshold").value(8));
    }

    @Test
    void withoutTheMetaGameOrALoginThereIsNoPrestige() throws Exception {
        mockMvc.perform(put("/api/users/me/meta-game")
                        .cookie(player)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"metaGameOptIn\":false}"))
                .andExpect(status().isNoContent());

        prestige()
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("The meta-game is off. Turn it on first"));
        mockMvc.perform(post("/api/achievements/prestige")).andExpect(status().isUnauthorized());
    }

    /** @param scope as JSON: null, or a quoted scope, followed by the activity id when there is one */
    private static String rule(String name, String statistic, String scope, boolean resets, String levels) {
        return String.format(
                "{\"name\":\"%s\",\"statistic\":\"%s\",\"scope\":%s,\"resetsAfterPrestige\":%b,\"secret\":false,\"levels\":%s}",
                name, statistic, scope, resets, levels);
    }

    private ResultActions save(String name, String statistic, String scope, boolean resets, String levels)
            throws Exception {
        return mockMvc.perform(post(RULES)
                .cookie(admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content(rule(name, statistic, scope, resets, levels)));
    }

    private long createRule(String name, String statistic, String scope, boolean resets, String levels)
            throws Exception {
        String body = save(name, statistic, scope, resets, levels)
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private static String settings(int threshold, int reward) {
        return String.format("{\"prestigeThreshold\":%d,\"prestigeReward\":%d}", threshold, reward);
    }

    private ResultActions putSettings(Cookie cookie, String settings) throws Exception {
        return mockMvc.perform(put(SETTINGS)
                .cookie(cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(settings));
    }

    private void saveSettings(int threshold, int reward) throws Exception {
        putSettings(admin, settings(threshold, reward)).andExpect(status().isOk());
    }

    private ResultActions prestige() throws Exception {
        return mockMvc.perform(post("/api/achievements/prestige").cookie(player));
    }

    private ResultActions myAchievements() throws Exception {
        return mockMvc.perform(get("/api/achievements").cookie(player)).andExpect(status().isOk());
    }

    // Straight into the table, which announces nothing. With the test's clock: a run starts at a moment of that clock.
    private void plays(long activityId, int cycles) {
        Timestamp now = Timestamp.from(mutableClock.instant());
        for (int cycle = 0; cycle < cycles; cycle++) {
            jdbcTemplate.update(
                    "INSERT INTO queue_play"
                            + " (activity_id, user_id, started_at, ended_at, played_seconds, counted, end_reason)"
                            + " VALUES (?, ?, ?, ?, 60, true, 'DONE')",
                    activityId,
                    playerId,
                    now,
                    now);
        }
    }

    private long createActivity(String name) {
        return queueFacade
                .createActivity(ActivityBuilder.builder()
                        .name(name)
                        .capacity(1)
                        .minimumCycleSeconds(0)
                        .build())
                .id();
    }

    private int count(String table) {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM " + table, Integer.class);
    }
}

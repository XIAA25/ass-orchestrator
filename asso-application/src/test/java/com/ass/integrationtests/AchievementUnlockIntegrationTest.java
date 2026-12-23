package com.ass.integrationtests;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ass.achievements.AchievementCheckListener;
import com.ass.domain.queue.ActivityBuilder;
import com.ass.facades.AchievementFacade;
import com.ass.facades.QueueFacade;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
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

/** Unlocking achievements, what they pay, and the player's own page (achievements spec, A-D7 to A-D10). */
class AchievementUnlockIntegrationTest extends AbstractIntegrationTest {

    private static final String RULES = "/api/admin/achievements";
    private static final String ONE_THREE_TEN = "[{\"threshold\":1,\"reward\":100},"
            + "{\"threshold\":3,\"reward\":300},{\"threshold\":10,\"reward\":1000}]";

    @Autowired
    private AchievementFacade achievementFacade;

    @Autowired
    private AchievementCheckListener achievementCheckListener;

    @Autowired
    private QueueFacade queueFacade;

    private Cookie admin;
    private Cookie player;
    private long playerId;
    private long maimai;
    private long chunithm;

    @BeforeEach
    void createPlayersAndActivities() throws Exception {
        admin = adminAccessCookie();
        MockHttpServletResponse registration = registerPlayer("test-player", "player-password");
        player = registration.getCookie("access_token");
        playerId = registeredPlayerId(registration);
        maimai = createActivity("maimai");
        chunithm = createActivity("CHUNITHM");
    }

    @Test
    void finishingACycleUnlocksAndPays() throws Exception {
        createRule(rule("Regular", "ANY_ACTIVITY", null, ONE_THREE_TEN));
        startSession();

        queueFacade.join(maimai, playerId);
        queueFacade.accept(maimai, playerId);
        mutableClock.advance(Duration.ofMinutes(1));
        queueFacade.done(maimai, playerId);

        await().atMost(Duration.ofSeconds(5)).until(() -> unlocks() == 1);
        myAchievements(player)
                .andExpect(jsonPath("$.balance").value(100))
                .andExpect(jsonPath("$.achievements[*].activityName", contains("CHUNITHM", "maimai")))
                .andExpect(jsonPath("$.achievements[1].value").value(1))
                .andExpect(jsonPath("$.achievements[1].levels[0].unlockedAt").value(notNullValue()))
                .andExpect(jsonPath("$.achievements[1].levels[1].unlockedAt").value(nullValue()));
    }

    @Test
    void aNewRuleUnlocksForPastPlaysExactlyWhatThePreviewSaid() throws Exception {
        plays(playerId, maimai, 3, true);
        plays(playerId, chunithm, 1, true);
        plays(playerId, chunithm, 5, false);
        String rule = rule("Regular", "ANY_ACTIVITY", null, ONE_THREE_TEN);

        preview(RULES + "/preview", rule)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.achievements").value(3))
                .andExpect(jsonPath("$.players").value(1))
                .andExpect(jsonPath("$.reward").value(500));
        assertThat(unlocks()).isZero();
        assertThat(count("achievement_rule")).isZero();

        createRule(rule);

        assertThat(unlocks()).isEqualTo(3);
        myAchievements(player).andExpect(jsonPath("$.balance").value(500));
    }

    @Test
    void checkingAgainPaysNothingMore() throws Exception {
        plays(playerId, maimai, 3, true);
        createRule(rule("Together", "ALL_ACTIVITIES", null, ONE_THREE_TEN));

        achievementFacade.checkPlayers(List.of(playerId));

        assertThat(unlocks()).isEqualTo(2);
        assertThat(count("currency_transaction")).isEqualTo(2);
    }

    @Test
    void simultaneousChecksNeverUnlockOrPayTwice() throws Exception {
        createRule(rule("Regular", "ANY_ACTIVITY", null, ONE_THREE_TEN));
        plays(playerId, maimai, 10, true);
        int attempts = 8;
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> checks = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(attempts)) {
            for (int attempt = 0; attempt < attempts; attempt++) {
                checks.add(executor.submit(() -> {
                    start.await();
                    achievementFacade.checkPlayers(List.of(playerId));
                    return null;
                }));
            }
            start.countDown();
            for (Future<?> check : checks) {
                check.get();
            }
        }

        assertThat(unlocks()).isEqualTo(3);
        myAchievements(player).andExpect(jsonPath("$.balance").value(1400));
    }

    @Test
    void theStartupCheckCatchesUpEveryone() throws Exception {
        createRule(rule("Regular", "ANY_ACTIVITY", null, ONE_THREE_TEN));
        plays(playerId, maimai, 1, true);

        achievementCheckListener.onStartup();

        await().atMost(Duration.ofSeconds(5)).until(() -> unlocks() == 1);
    }

    @Test
    void withoutTheMetaGameNothingUnlocksUntilItIsSwitchedOnAgain() throws Exception {
        switchMetaGame(false);
        plays(playerId, maimai, 1, true);
        createRule(rule("Regular", "ANY_ACTIVITY", null, ONE_THREE_TEN));

        assertThat(unlocks()).isZero();
        mockMvc.perform(get("/api/achievements").cookie(player))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("The meta-game is off. Turn it on first"));

        switchMetaGame(true);

        assertThat(unlocks()).isEqualTo(1);
        myAchievements(player).andExpect(jsonPath("$.balance").value(100));
    }

    @Test
    void aRuleThatIsOffUnlocksNothingButWhatPlayersHaveStays() throws Exception {
        plays(playerId, maimai, 1, true);
        long id = createRule(rule("Regular", "ANY_ACTIVITY", null, ONE_THREE_TEN));
        updateRule(id, ruleWithSwitch("Regular", "ANY_ACTIVITY", null, ONE_THREE_TEN, false))
                .andExpect(status().isOk());
        plays(playerId, maimai, 2, true);

        achievementFacade.checkPlayers(List.of(playerId));

        assertThat(unlocks()).isEqualTo(1);
        myAchievements(player)
                .andExpect(jsonPath("$.balance").value(100))
                .andExpect(jsonPath("$.achievements.length()").value(1))
                .andExpect(jsonPath("$.achievements[0].levels[*].threshold", contains(1)));
    }

    @Test
    void switchingARuleOnUnlocksAndPaysWhoReachedItMeanwhileAndNobodyTwice() throws Exception {
        plays(playerId, maimai, 1, true);
        long id = createRule(rule("Regular", "ANY_ACTIVITY", null, ONE_THREE_TEN));
        updateRule(id, ruleWithSwitch("Regular", "ANY_ACTIVITY", null, ONE_THREE_TEN, false))
                .andExpect(status().isOk());
        MockHttpServletResponse registration = registerPlayer("other-player", "player-password");
        plays(registeredPlayerId(registration), maimai, 1, true);
        plays(playerId, maimai, 2, true);

        updateRule(id, ruleWithSwitch("Regular", "ANY_ACTIVITY", null, ONE_THREE_TEN, true))
                .andExpect(status().isOk());

        // The first level was paid before; only the second is new for this player.
        myAchievements(player).andExpect(jsonPath("$.balance").value(400));
        myAchievements(registration.getCookie("access_token"))
                .andExpect(jsonPath("$.balance").value(100));
        assertThat(unlocks()).isEqualTo(3);
    }

    @Test
    void anActivityThatIsOffIsNoLongerSomethingToDo() throws Exception {
        plays(playerId, maimai, 1, true);
        createRule(rule("Regular", "ANY_ACTIVITY", null, ONE_THREE_TEN));
        switchOff(maimai);
        switchOff(chunithm);

        myAchievements(player)
                .andExpect(jsonPath("$.achievements.length()").value(1))
                .andExpect(jsonPath("$.achievements[0].activityName").value("maimai"))
                .andExpect(jsonPath("$.achievements[0].levels[*].threshold", contains(1)));
    }

    @Test
    void aChangedRewardOnlyCountsForLaterUnlocks() throws Exception {
        plays(playerId, maimai, 1, true);
        long id = createRule(rule("Regular", "ANY_ACTIVITY", null, ONE_THREE_TEN));
        String dearer = ONE_THREE_TEN.replace("100}", "150}").replace("300}", "350}");

        updateRule(id, ruleWithSwitch("Regular", "ANY_ACTIVITY", null, dearer, true))
                .andExpect(status().isOk());
        plays(playerId, maimai, 2, true);
        achievementFacade.checkPlayers(List.of(playerId));

        myAchievements(player)
                .andExpect(jsonPath("$.balance").value(450))
                .andExpect(jsonPath("$.achievements[1].levels[*].reward", contains(100, 350, 1000)));
    }

    @Test
    void onceSomebodyHasItWhatItCountsAndTheirLevelsAreFixed() throws Exception {
        plays(playerId, maimai, 1, true);
        long id = createRule(rule("Regular", "ANY_ACTIVITY", null, ONE_THREE_TEN));
        String withoutTheFirst = "[{\"threshold\":3,\"reward\":300}]";
        String withANewOne = "[{\"threshold\":1,\"reward\":100},{\"threshold\":2,\"reward\":200}]";

        mockMvc.perform(get(RULES).cookie(admin)).andExpect(jsonPath("$[0].unlockedThresholds", contains(1)));
        updateRule(id, ruleWithSwitch("Regular", "ALL_ACTIVITIES", null, ONE_THREE_TEN, true))
                .andExpect(status().isConflict());
        updateRule(id, ruleWithSwitch("Regular", "ANY_ACTIVITY", null, withoutTheFirst, true))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail")
                        .value("Somebody already unlocked the level that reaches 1, so it has to stay"));
        preview(RULES + "/" + id + "/preview", ruleWithSwitch("R", "ALL_ACTIVITIES", null, ONE_THREE_TEN, true))
                .andExpect(status().isConflict());

        updateRule(id, ruleWithSwitch("Renamed", "ANY_ACTIVITY", null, withANewOne, true))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.levels[*].threshold", contains(1, 2)));
        assertThat(unlocks()).isEqualTo(1);
    }

    @Test
    void previewingAChangeOnlyCountsWhatIsNew() throws Exception {
        plays(playerId, maimai, 2, true);
        long id = createRule(rule("Regular", "ANY_ACTIVITY", null, ONE_THREE_TEN));
        String withANewOne = "[{\"threshold\":1,\"reward\":100},{\"threshold\":2,\"reward\":200}]";

        preview(RULES + "/" + id + "/preview", ruleWithSwitch("Regular", "ANY_ACTIVITY", null, withANewOne, true))
                .andExpect(jsonPath("$.achievements").value(1))
                .andExpect(jsonPath("$.reward").value(200));
        preview(RULES + "/" + id + "/preview", ruleWithSwitch("Regular", "ANY_ACTIVITY", null, withANewOne, false))
                .andExpect(jsonPath("$.achievements").value(0));
    }

    @Test
    void hoursOnOneActivityAndDifferentActivitiesUnlockToo() throws Exception {
        playFor(playerId, maimai, 5400);
        playFor(playerId, maimai, 1800);
        playFor(playerId, chunithm, 7200);

        createRule(rule("Veteran", "ONE_ACTIVITY", maimai, "[{\"threshold\":2,\"reward\":100}]")
                .replace("CYCLES", "TOTAL_HOURS"));
        createRule(
                "{\"name\":\"Explorer\",\"statistic\":\"DIFFERENT_ACTIVITIES\",\"resetsAfterPrestige\":false,\"secret\":false,"
                        + "\"levels\":[{\"threshold\":2,\"reward\":50}]}");

        myAchievements(player)
                .andExpect(jsonPath("$.balance").value(150))
                .andExpect(jsonPath("$.achievements[*].name", contains("Explorer", "Veteran")))
                .andExpect(jsonPath("$.achievements[*].value", contains(2, 2)));
    }

    @Test
    void onlyAnAdminPreviewsAndTheOwnPageNeedsALogin() throws Exception {
        mockMvc.perform(post(RULES + "/preview")
                        .cookie(player)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rule("Regular", "ANY_ACTIVITY", null, ONE_THREE_TEN)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/achievements")).andExpect(status().isUnauthorized());
    }

    private static String rule(String name, String scope, Long activityId, String levels) {
        return String.format(
                "{\"name\":\"%s\",\"statistic\":\"CYCLES\",\"scope\":\"%s\",\"activityId\":%s,"
                        + "\"resetsAfterPrestige\":false,\"secret\":false,\"levels\":%s}",
                name, scope, activityId, levels);
    }

    private static String ruleWithSwitch(String name, String scope, Long activityId, String levels, boolean enabled) {
        return rule(name, scope, activityId, levels).replaceFirst("}$", ",\"enabled\":" + enabled + "}");
    }

    private long createRule(String rule) throws Exception {
        String body = preview(RULES, rule)
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private ResultActions updateRule(long id, String rule) throws Exception {
        return mockMvc.perform(put(RULES + "/" + id)
                .cookie(admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content(rule));
    }

    private ResultActions preview(String url, String rule) throws Exception {
        return mockMvc.perform(
                post(url).cookie(admin).contentType(MediaType.APPLICATION_JSON).content(rule));
    }

    private ResultActions myAchievements(Cookie cookie) throws Exception {
        return mockMvc.perform(get("/api/achievements").cookie(cookie)).andExpect(status().isOk());
    }

    private void switchMetaGame(boolean on) throws Exception {
        mockMvc.perform(put("/api/users/me/meta-game")
                        .cookie(player)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"metaGameOptIn\":" + on + "}"))
                .andExpect(status().isNoContent());
    }

    private void plays(long userId, long activityId, int cycles, boolean counted) {
        for (int cycle = 0; cycle < cycles; cycle++) {
            play(userId, activityId, 60, counted);
        }
    }

    private void playFor(long userId, long activityId, long seconds) {
        play(userId, activityId, seconds, true);
    }

    // Straight into the table: past plays, which announce nothing.
    private void play(long userId, long activityId, long seconds, boolean counted) {
        jdbcTemplate.update(
                "INSERT INTO queue_play (activity_id, user_id, started_at, ended_at, played_seconds, counted, end_reason)"
                        + " VALUES (?, ?, now(), now(), ?, ?, 'DONE')",
                activityId,
                userId,
                seconds,
                counted);
    }

    private long createActivity(String name) {
        return queueFacade
                .createActivity(ActivityBuilder.builder()
                        .name(name)
                        .capacity(1)
                        .minimumCycleSeconds(0)
                        // So the balance is only what the achievements pay.
                        .coinsPerCycle(0)
                        .build())
                .id();
    }

    private void switchOff(long activityId) {
        queueFacade.updateActivity(
                activityId,
                ActivityBuilder.builder(queueFacade.getActivity(activityId))
                        .enabled(false)
                        .build());
    }

    private int unlocks() {
        return count("achievement_unlock");
    }

    private int count(String table) {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM " + table, Integer.class);
    }
}

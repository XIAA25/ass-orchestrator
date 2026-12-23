package com.ass.integrationtests;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ass.domain.achievement.AchievementLevel;
import com.ass.domain.achievement.AchievementLevelBuilder;
import com.ass.domain.achievement.AchievementRule;
import com.ass.domain.achievement.AchievementRuleBuilder;
import com.ass.domain.achievement.AchievementRuleOverview;
import com.ass.domain.achievement.AchievementScope;
import com.ass.domain.achievement.AchievementStatistic;
import com.ass.domain.queue.ActivityBuilder;
import com.ass.facades.AchievementFacade;
import com.ass.facades.QueueFacade;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class AchievementRuleIntegrationTest extends AbstractIntegrationTest {

    private static final String ACHIEVEMENTS = "/api/admin/achievements";
    private static final String ONE_LEVEL = "[{\"threshold\":1,\"reward\":100}]";

    @Autowired
    private AchievementFacade achievementFacade;

    @Autowired
    private QueueFacade queueFacade;

    @Test
    void aNewRuleStartsOnWithItsLevelsSortedAndItsNameTrimmed() throws Exception {
        Cookie admin = adminAccessCookie();

        create(
                        admin,
                        "  Regular ",
                        "CYCLES",
                        "\"ANY_ACTIVITY\"",
                        "null",
                        "[{\"threshold\":10,\"reward\":500},{\"threshold\":1,\"reward\":100}]")
                .andExpect(status().isCreated());

        mockMvc.perform(get(ACHIEVEMENTS).cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Regular"))
                .andExpect(jsonPath("$[0].statistic").value("CYCLES"))
                .andExpect(jsonPath("$[0].scope").value("ANY_ACTIVITY"))
                .andExpect(jsonPath("$[0].activityId").value(nullValue()))
                .andExpect(jsonPath("$[0].enabled").value(true))
                .andExpect(jsonPath("$[0].levels[*].threshold", contains(1, 10)))
                .andExpect(jsonPath("$[0].levels[*].reward", contains(100, 500)));
    }

    @Test
    void aRuleCanBeAboutOneActivityEvenOneThatIsOffOrAboutNone() throws Exception {
        Cookie admin = adminAccessCookie();
        long maimai = createActivity("maimai");
        queueFacade.updateActivity(
                maimai,
                ActivityBuilder.builder(queueFacade.getActivity(maimai))
                        .enabled(false)
                        .build());

        create(admin, "Veteran", "TOTAL_HOURS", "\"ONE_ACTIVITY\"", String.valueOf(maimai), ONE_LEVEL)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.activityId").value(maimai));
        create(admin, "explorer", "DIFFERENT_ACTIVITIES", "null", "null", ONE_LEVEL)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.scope").value(nullValue()));

        mockMvc.perform(get(ACHIEVEMENTS).cookie(admin))
                .andExpect(jsonPath("$[*].name", contains("explorer", "Veteran")));
    }

    static Stream<Arguments> invalidRules() {
        String any = "\"ANY_ACTIVITY\"";
        String level = "{\"threshold\":1,\"reward\":100}";
        return Stream.of(
                Arguments.of(" ", "CYCLES", any, "null", ONE_LEVEL, "name must be 1 to 80"),
                Arguments.of("x".repeat(81), "CYCLES", any, "null", ONE_LEVEL, "name must be 1 to 80"),
                Arguments.of("a", "CYCLES", "null", "null", ONE_LEVEL, "Choose on which activities"),
                Arguments.of("a", "DIFFERENT_ACTIVITIES", any, "null", ONE_LEVEL, "not about particular activities"),
                Arguments.of("a", "CYCLES", "\"ONE_ACTIVITY\"", "null", ONE_LEVEL, "Choose an activity only when"),
                Arguments.of("a", "CYCLES", any, "1", ONE_LEVEL, "Choose an activity only when"),
                Arguments.of("a", "CYCLES", any, "null", "[]", "needs 1 to 20 levels"),
                Arguments.of("a", "CYCLES", any, "null", "[" + level + "," + level + "]", "the same number"),
                Arguments.of(
                        "a", "CYCLES", any, "null", "[{\"threshold\":0,\"reward\":100}]", "must reach must be between"),
                Arguments.of("a", "CYCLES", any, "null", "[{\"threshold\":1,\"reward\":0}]", "reward must be between"));
    }

    @ParameterizedTest
    @MethodSource("invalidRules")
    void aRuleThatMakesNoSenseIsRefusedWithTheReason(
            String name, String statistic, String scope, String activityId, String levels, String reason)
            throws Exception {
        String body = create(adminAccessCookie(), name, statistic, scope, activityId, levels)
                .andExpect(status().isBadRequest())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(JsonPath.<String>read(body, "$.detail")).contains(reason);
        assertThat(count("achievement_rule")).isZero();
    }

    @Test
    void missingFieldsAndUnknownStatisticsAreRefused() throws Exception {
        Cookie admin = adminAccessCookie();

        create(admin, "a", "LONGEST_PLAY", "null", "null", ONE_LEVEL).andExpect(status().isBadRequest());
        create(admin, "a", "CYCLES", "\"ANY_ACTIVITY\"", "null", "[{\"threshold\":1}]")
                .andExpect(status().isBadRequest());
        create(admin, "a", "CYCLES", "\"ANY_ACTIVITY\"", "null", "[null]").andExpect(status().isBadRequest());
        create(admin, "a", "CYCLES", "\"ANY_ACTIVITY\"", "null", "null").andExpect(status().isBadRequest());

        assertThat(count("achievement_rule")).isZero();
    }

    @Test
    void anUnknownActivityOrRuleIsNotFound() throws Exception {
        Cookie admin = adminAccessCookie();

        create(admin, "a", "CYCLES", "\"ONE_ACTIVITY\"", "999", ONE_LEVEL).andExpect(status().isNotFound());
        update(admin, 999, "a", ONE_LEVEL, true)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Achievement with id 999 not found"));
    }

    @Test
    void changingTheLevelsKeepsTheRowsOfThoseThatStay() throws Exception {
        Cookie admin = adminAccessCookie();
        long id = createdId(create(
                admin,
                "Regular",
                "CYCLES",
                "\"ANY_ACTIVITY\"",
                "null",
                "[{\"threshold\":1,\"reward\":100},{\"threshold\":3,\"reward\":200}]"));
        long levelThree = levelId(3);

        update(admin, id, "Regular", "[{\"threshold\":3,\"reward\":250},{\"threshold\":10,\"reward\":500}]", false)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false))
                .andExpect(jsonPath("$.levels[*].threshold", contains(3, 10)))
                .andExpect(jsonPath("$.levels[*].reward", contains(250, 500)));

        assertThat(levelId(3)).isEqualTo(levelThree);
        assertThat(count("achievement_level")).isEqualTo(2);
    }

    @Test
    void simultaneousChangesNeverStoreALevelTwice() throws Exception {
        long id = createdId(create(adminAccessCookie(), "Regular", "CYCLES", "\"ANY_ACTIVITY\"", "null", ONE_LEVEL));
        AchievementRule changed = AchievementRuleBuilder.builder()
                .id(id)
                .name("Regular")
                .statistic(AchievementStatistic.CYCLES)
                .scope(AchievementScope.ANY_ACTIVITY)
                .levels(List.of(level(1), level(3), level(10)))
                .enabled(true)
                .build();
        int attempts = 8;
        CountDownLatch start = new CountDownLatch(1);
        List<Future<AchievementRuleOverview>> results = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(attempts)) {
            for (int attempt = 0; attempt < attempts; attempt++) {
                results.add(executor.submit(() -> {
                    start.await();
                    return achievementFacade.updateRule(changed);
                }));
            }
            start.countDown();
            for (Future<AchievementRuleOverview> result : results) {
                result.get();
            }
        }

        assertThat(count("achievement_level")).isEqualTo(3);
    }

    @Test
    void onlyAnAdminManagesAchievementsAndNobodyDeletesThem() throws Exception {
        Cookie admin = adminAccessCookie();
        Cookie player = playerAccessCookie();
        long id = createdId(create(admin, "Regular", "CYCLES", "\"ANY_ACTIVITY\"", "null", ONE_LEVEL));

        mockMvc.perform(get(ACHIEVEMENTS).cookie(player)).andExpect(status().isForbidden());
        create(player, "Mine", "CYCLES", "\"ANY_ACTIVITY\"", "null", ONE_LEVEL).andExpect(status().isForbidden());
        update(player, id, "Mine", ONE_LEVEL, true).andExpect(status().isForbidden());
        mockMvc.perform(get(ACHIEVEMENTS)).andExpect(status().isUnauthorized());
        mockMvc.perform(delete(ACHIEVEMENTS + "/" + id).cookie(admin)).andExpect(status().isMethodNotAllowed());

        assertThat(jdbcTemplate.queryForList("SELECT name FROM achievement_rule", String.class))
                .containsExactly("Regular");
    }

    private ResultActions create(
            Cookie cookie, String name, String statistic, String scope, String activityId, String levels)
            throws Exception {
        return mockMvc.perform(post(ACHIEVEMENTS)
                .cookie(cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(String.format(
                        "{\"name\":\"%s\",\"statistic\":\"%s\",\"scope\":%s,\"activityId\":%s,"
                                + "\"resetsAfterPrestige\":false,\"secret\":false,\"levels\":%s}",
                        name, statistic, scope, activityId, levels)));
    }

    /** Cycles on any activity, with these levels. */
    private ResultActions update(Cookie cookie, long id, String name, String levels, boolean enabled) throws Exception {
        return mockMvc.perform(put(ACHIEVEMENTS + "/" + id)
                .cookie(cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(String.format(
                        "{\"name\":\"%s\",\"statistic\":\"CYCLES\",\"scope\":\"ANY_ACTIVITY\","
                                + "\"resetsAfterPrestige\":false,\"secret\":false,\"levels\":%s,\"enabled\":%b}",
                        name, levels, enabled)));
    }

    private static long createdId(ResultActions creation) throws Exception {
        String body = creation.andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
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

    private static AchievementLevel level(int threshold) {
        return AchievementLevelBuilder.builder()
                .threshold(threshold)
                .reward(100)
                .build();
    }

    private long levelId(int threshold) {
        return jdbcTemplate.queryForObject(
                "SELECT id FROM achievement_level WHERE threshold = ?", Long.class, threshold);
    }

    private int count(String table) {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM " + table, Integer.class);
    }
}

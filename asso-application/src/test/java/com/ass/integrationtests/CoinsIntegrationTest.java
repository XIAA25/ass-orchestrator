package com.ass.integrationtests;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ass.domain.queue.ActivityBuilder;
import com.ass.facades.QueueFacade;
import com.ass.services.CurrencyService;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.ResultActions;

/** What cycles pay, and coins given by an admin (gacha spec, G-D7). */
class CoinsIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private QueueFacade queueFacade;

    @Autowired
    private CurrencyService currencyService;

    private Cookie admin;
    private Cookie player;
    private long playerId;

    @BeforeEach
    void createPlayerAndStartTheSession() throws Exception {
        startSession();
        admin = adminAccessCookie();
        MockHttpServletResponse registration = registerPlayer("alice", "player-password");
        player = registration.getCookie("access_token");
        playerId = registeredPlayerId(registration);
    }

    @Test
    void aCyclePaysTheDefaultOrTheActivitysOwnAmount() {
        playOnce(activity("maimai", null), 60);
        assertThat(balance()).isEqualTo(100);

        playOnce(activity("Clean the kitchen", 500), 60);
        assertThat(balance()).isEqualTo(600);

        playOnce(activity("Free play", 0), 60);
        assertThat(balance()).isEqualTo(600);
        assertThat(count("currency_transaction")).isEqualTo(2);
    }

    @Test
    void theBoardSaysWhatEachActivityPays() throws Exception {
        activity("Clean the kitchen", 500);
        activity("maimai", null);

        mockMvc.perform(get("/api/board").cookie(player))
                .andExpect(jsonPath("$.activities[0].coinsPerCycle").value(500))
                .andExpect(jsonPath("$.activities[1].coinsPerCycle").value(100));
    }

    @Test
    void theDefaultComesFromTheSettings() throws Exception {
        long maimai = activity("maimai", null);
        mockMvc.perform(put("/api/admin/settings/queue")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"turnOfferSeconds": 120, "crossActivityTurnOfferSeconds": 30,
                                 "courtesyCooldownSeconds": 0, "maxCatchUpCycles": 1, "coinsPerCycle": 250}"""))
                .andExpect(status().isOk());

        playOnce(maimai, 60);

        assertThat(balance()).isEqualTo(250);
    }

    @Test
    void aPlayTooShortToCountPaysNothing() {
        playOnce(activity("maimai", null), 59);

        assertThat(count("queue_play")).isEqualTo(1);
        assertThat(balance()).isZero();
    }

    @Test
    void everyWayOfEndingACountedPlayPays() {
        long maimai = activity("maimai", null);
        startPlaying(maimai);
        mutableClock.advance(Duration.ofSeconds(60));
        queueFacade.kick(maimai, playerId);
        assertThat(balance()).isEqualTo(100);

        startPlaying(maimai);
        mutableClock.advance(Duration.ofSeconds(60));
        queueFacade.endSession();
        assertThat(balance()).isEqualTo(200);
    }

    @Test
    void cyclesWithTheMetaGameOffNeverPay() throws Exception {
        long maimai = activity("maimai", null);
        metaGame(false);
        playOnce(maimai, 60);
        metaGame(true);
        assertThat(balance()).isZero();

        mutableClock.advance(Duration.ofSeconds(10));
        playOnce(maimai, 60);
        assertThat(balance()).isEqualTo(100);
    }

    @Test
    void anActivitysAmountIsStoredChangedAndChecked() throws Exception {
        long id = activity("maimai", null);
        String body = "{\"name\":\"maimai\",\"capacity\":1,\"minimumCycleSeconds\":60,\"enabled\":true%s}";

        updateActivity(id, String.format(body, ",\"coinsPerCycle\":500"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.coinsPerCycle").value(500));
        for (String refused : new String[] {"-1", "1000001"}) {
            updateActivity(id, String.format(body, ",\"coinsPerCycle\":" + refused))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail").value("Coins per cycle must be between 0 and 1000000"));
        }
        updateActivity(id, String.format(body, ""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.coinsPerCycle").isEmpty());
    }

    @Test
    void anAdminGivesCoins() throws Exception {
        give(admin, playerId, "{\"amount\":750}").andExpect(status().isNoContent());

        mockMvc.perform(get("/api/achievements").cookie(player))
                .andExpect(jsonPath("$.balance").value(750));
    }

    @Test
    void aGiftIsRefusedForAWrongAmountOrPlayer() throws Exception {
        for (String body : new String[] {"{\"amount\":0}", "{\"amount\":-5}", "{\"amount\":1000001}", "{}"}) {
            give(admin, playerId, body).andExpect(status().isBadRequest());
        }
        give(admin, 999_999, "{\"amount\":5}").andExpect(status().isNotFound());
        give(player, playerId, "{\"amount\":5}").andExpect(status().isForbidden());

        metaGame(false);
        give(admin, playerId, "{\"amount\":5}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("alice is banned or has the meta-game off"));
        metaGame(true);
        mockMvc.perform(post("/api/admin/users/" + playerId + "/ban").cookie(admin))
                .andExpect(status().isOk());
        give(admin, playerId, "{\"amount\":5}").andExpect(status().isConflict());

        assertThat(count("currency_transaction")).isZero();
    }

    private long activity(String name, Integer coinsPerCycle) {
        return queueFacade
                .createActivity(ActivityBuilder.builder()
                        .name(name)
                        .capacity(1)
                        .minimumCycleSeconds(60)
                        .coinsPerCycle(coinsPerCycle)
                        .build())
                .id();
    }

    private void startPlaying(long activityId) {
        queueFacade.join(activityId, playerId);
        queueFacade.accept(activityId, playerId);
    }

    private void playOnce(long activityId, int seconds) {
        startPlaying(activityId);
        mutableClock.advance(Duration.ofSeconds(seconds));
        queueFacade.done(activityId, playerId);
    }

    private long balance() {
        return currencyService.getBalance(playerId).longValueExact();
    }

    private int count(String table) {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM " + table, Integer.class);
    }

    private void metaGame(boolean on) throws Exception {
        mockMvc.perform(put("/api/users/me/meta-game")
                        .cookie(player)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"metaGameOptIn\":" + on + "}"))
                .andExpect(status().isNoContent());
    }

    private ResultActions updateActivity(long id, String body) throws Exception {
        return mockMvc.perform(put("/api/admin/activities/" + id)
                .cookie(admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private ResultActions give(Cookie cookie, long userId, String body) throws Exception {
        return mockMvc.perform(post("/api/admin/users/" + userId + "/coins")
                .cookie(cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }
}

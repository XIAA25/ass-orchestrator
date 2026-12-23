package com.ass.integrationtests;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ass.domain.queue.ActivityBuilder;
import com.ass.facades.QueueFacade;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/**
 * The queue's admin settings (settings spec S-D5): who may read and change them, validation, and that a change
 * applies from the next turn offer, cooldown or join while deadlines already set stay as they are.
 */
class QueueSettingsIntegrationTest extends AbstractIntegrationTest {

    private static final String SETTINGS = "/api/admin/settings/queue";

    @Autowired
    private QueueFacade queueFacade;

    private Cookie admin;

    @BeforeEach
    void startTheSessionAndLogInAsAdmin() throws Exception {
        startSession();
        admin = adminAccessCookie();
    }

    @Test
    void theDefaultsAreTheValuesTheConfigurationHadBefore() throws Exception {
        mockMvc.perform(get(SETTINGS).cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.turnOfferSeconds").value(120))
                .andExpect(jsonPath("$.crossActivityTurnOfferSeconds").value(30))
                .andExpect(jsonPath("$.courtesyCooldownSeconds").value(10))
                .andExpect(jsonPath("$.maxCatchUpCycles").value(1))
                .andExpect(jsonPath("$.coinsPerCycle").value(100));
    }

    @Test
    void onlyAnAdminReadsOrChangesTheSettings() throws Exception {
        Cookie player = playerAccessCookie();
        mockMvc.perform(get(SETTINGS)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(SETTINGS).cookie(player)).andExpect(status().isForbidden());
        update(player, 60, 20, 5, 2).andExpect(status().isForbidden());

        mockMvc.perform(get(SETTINGS).cookie(admin))
                .andExpect(jsonPath("$.turnOfferSeconds").value(120));
    }

    @Test
    void anUpdateIsStoredReturnedAndShownOnTheBoard() throws Exception {
        update(admin, 60, 20, 0, 3)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.turnOfferSeconds").value(60))
                .andExpect(jsonPath("$.crossActivityTurnOfferSeconds").value(20))
                .andExpect(jsonPath("$.courtesyCooldownSeconds").value(0))
                .andExpect(jsonPath("$.maxCatchUpCycles").value(3))
                .andExpect(jsonPath("$.coinsPerCycle").value(250));

        mockMvc.perform(get(SETTINGS).cookie(admin))
                .andExpect(jsonPath("$.turnOfferSeconds").value(60));
        mockMvc.perform(get("/api/board").cookie(playerAccessCookie()))
                .andExpect(jsonPath("$.queueSettings.turnOfferSeconds").value(60))
                .andExpect(jsonPath("$.queueSettings.crossActivityTurnOfferSeconds")
                        .value(20))
                .andExpect(jsonPath("$.queueSettings.courtesyCooldownSeconds").value(0))
                .andExpect(jsonPath("$.queueSettings.maxCatchUpCycles").value(3));
    }

    @Test
    void invalidOrIncompleteSettingsAreRefusedAndNothingChanges() throws Exception {
        update(admin, 20, 10, 10, 1)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Time to accept a turn must be between 30 and 600 seconds"));
        update(admin, 60, 90, 10, 1)
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.detail")
                                .value(
                                        "Time to accept while playing elsewhere cannot be longer than the time to accept a turn"));
        mockMvc.perform(put(SETTINGS)
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"turnOfferSeconds\": 60}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get(SETTINGS).cookie(admin))
                .andExpect(jsonPath("$.turnOfferSeconds").value(120))
                .andExpect(jsonPath("$.crossActivityTurnOfferSeconds").value(30));
    }

    @Test
    void theSettingsCanBeChangedWhilePausedAndWithoutAnEvent() throws Exception {
        queueFacade.pause();
        update(admin, 60, 20, 10, 1).andExpect(status().isOk());
        queueFacade.resume();
        queueFacade.endSession();
        update(admin, 90, 20, 10, 1).andExpect(status().isOk());
    }

    @Test
    void aNewTurnOfferTimeAppliesToTheNextOfferNotToOneAlreadyMade() throws Exception {
        long maimai = activity("maimai");
        long wacca = activity("wacca");
        Cookie ann = player("ann");
        Cookie bob = player("bob");
        update(admin, 60, 20, 10, 1).andExpect(status().isOk());

        Instant annOffered = mutableClock.instant();
        Instant annDeadline = offerExpiresAt(act(ann, maimai, "join"), 0);
        assertThat(annDeadline).isEqualTo(annOffered.plusSeconds(60));

        update(admin, 300, 20, 10, 1).andExpect(status().isOk());
        mutableClock.advance(Duration.ofSeconds(5));
        Instant board = offerExpiresAt(
                mockMvc.perform(get("/api/activities/" + maimai + "/queue").cookie(ann)), 0);
        assertThat(board).isEqualTo(annDeadline);

        // Bob plays on wacca, then is offered maimai's free seat: the shorter time, read at that moment.
        act(bob, wacca, "join");
        act(bob, wacca, "accept").andExpect(status().isOk());
        act(ann, maimai, "skip").andExpect(status().isOk());
        Instant bobOffered = mutableClock.instant();
        assertThat(offerExpiresAt(act(bob, maimai, "join"), 0)).isEqualTo(bobOffered.plusSeconds(20));
    }

    @Test
    void theCourtesyCooldownUsesTheSettingAndZeroSwitchesItOff() throws Exception {
        long maimai = activity("maimai");
        Cookie ann = player("ann");
        update(admin, 120, 30, 25, 1).andExpect(status().isOk());
        playOnce(ann, maimai);
        act(ann, maimai, "join")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Courtesy cooldown: 25 s remaining"));

        mutableClock.advance(Duration.ofSeconds(25));
        update(admin, 120, 30, 0, 1).andExpect(status().isOk());
        playOnce(ann, maimai);
        act(ann, maimai, "join").andExpect(status().isOk());
    }

    @Test
    void theMaximumCatchUpComesFromTheSettings() throws Exception {
        long maimai = activity("maimai");
        Cookie ann = player("ann");
        Cookie bob = player("bob");
        Cookie nora = player("nora");
        Cookie olga = player("olga");
        act(ann, maimai, "join");
        act(ann, maimai, "accept");
        act(bob, maimai, "join");
        for (int turn = 0; turn < 5; turn++) { // 5 cycles each; ann is on the seat again
            act(ann, maimai, "done");
            act(bob, maimai, "accept");
            act(ann, maimai, "join");
            act(bob, maimai, "done");
            act(ann, maimai, "accept");
            act(bob, maimai, "join");
        }

        // Maximum catch-up 3: Nora (0) is counted as 2 (pace 5 - 3), in front of Bob (5).
        update(admin, 120, 30, 10, 3).andExpect(status().isOk());
        act(nora, maimai, "join")
                .andExpect(jsonPath("$.waiting[*].username", contains("nora", "bob")))
                .andExpect(jsonPath("$.waiting[0].forgivenCycles").value(2));

        // Maximum catch-up 0: Olga (0) is counted as 5, like Bob, and queues behind him.
        update(admin, 120, 30, 10, 0).andExpect(status().isOk());
        act(olga, maimai, "join")
                .andExpect(jsonPath("$.waiting[*].username", contains("nora", "bob", "olga")))
                .andExpect(jsonPath("$.waiting[2].forgivenCycles").value(5))
                .andExpect(jsonPath("$.waiting[2].catchUps").value(0));
    }

    private void playOnce(Cookie player, long activityId) throws Exception {
        act(player, activityId, "join").andExpect(status().isOk());
        act(player, activityId, "accept").andExpect(status().isOk());
        act(player, activityId, "done").andExpect(status().isOk());
    }

    private ResultActions update(Cookie cookie, int turnOffer, int crossActivity, int cooldown, int maxCatchUp)
            throws Exception {
        return mockMvc.perform(put(SETTINGS)
                .cookie(cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"turnOfferSeconds": %d, "crossActivityTurnOfferSeconds": %d,
                         "courtesyCooldownSeconds": %d, "maxCatchUpCycles": %d, "coinsPerCycle": 250}""".formatted(turnOffer, crossActivity, cooldown, maxCatchUp)));
    }

    private static Instant offerExpiresAt(ResultActions queueResponse, int index) throws Exception {
        String json = queueResponse.andReturn().getResponse().getContentAsString();
        return Instant.parse(JsonPath.read(json, "$.offered[" + index + "].offerExpiresAt"));
    }

    private long activity(String name) {
        return queueFacade
                .createActivity(ActivityBuilder.builder()
                        .name(name)
                        .capacity(1)
                        .minimumCycleSeconds(0)
                        .build())
                .id();
    }

    private Cookie player(String username) throws Exception {
        return registerPlayer(username, "player-password").getCookie("access_token");
    }

    private ResultActions act(Cookie player, long activityId, String action) throws Exception {
        return mockMvc.perform(
                post("/api/activities/" + activityId + "/queue/" + action).cookie(player));
    }
}

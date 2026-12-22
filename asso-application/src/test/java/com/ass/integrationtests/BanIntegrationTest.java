package com.ass.integrationtests;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ass.domain.queue.ActivityBuilder;
import com.ass.exceptions.UserBannedException;
import com.ass.facades.QueueFacade;
import com.ass.genericrepositories.UserCoreRepository;
import com.ass.services.BanService;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

class BanIntegrationTest extends AbstractIntegrationTest {

    private static final String PASSWORD = "player-password";
    private static final String BANNED = "This account is banned";

    @Autowired
    private QueueFacade queueFacade;

    @Autowired
    private BanService banService;

    @Autowired
    private UserCoreRepository userCoreRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private Cookie admin;
    private Player ann;
    private Player bob;

    @BeforeEach
    void startWithAnAdminAndTwoPlayers() throws Exception {
        startSession();
        admin = adminAccessCookie();
        ann = player("ann");
        bob = player("bob");
    }

    @Test
    void banningEndsThePlayLeavesEveryQueueAndOffersTheSeat() throws Exception {
        long maimai = activity("maimai", 1);
        long chunithm = activity("chunithm", 1);
        play(ann, maimai);
        act(bob, maimai, "join");
        Player cid = player("cid");
        play(cid, chunithm);
        act(ann, chunithm, "join");
        mutableClock.advance(Duration.ofSeconds(40));

        ban(ann).andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("ann"))
                .andExpect(jsonPath("$.bannedAt").isString());

        assertThat(entriesOf(ann)).isZero();
        queue(maimai)
                .andExpect(jsonPath("$.playing", empty()))
                .andExpect(jsonPath("$.offered[*].username", contains("bob")));
        queue(chunithm).andExpect(jsonPath("$.playing[*].username", contains("cid")));
        assertThat(jdbcTemplate.queryForMap("SELECT end_reason, played_seconds, counted FROM queue_play"))
                .containsEntry("end_reason", "KICKED")
                .containsEntry("played_seconds", 40L)
                .containsEntry("counted", true);
    }

    @Test
    void banningSomeoneHoldingAnOfferPassesItOn() throws Exception {
        long maimai = activity("maimai", 1);
        act(ann, maimai, "join");
        act(bob, maimai, "join");

        ban(ann).andExpect(status().isOk());

        queue(maimai).andExpect(jsonPath("$.offered[*].username", contains("bob")));
    }

    @Test
    void banningWorksWhilePausedWithoutMovingTheQueue() throws Exception {
        long maimai = activity("maimai", 1);
        play(ann, maimai);
        act(bob, maimai, "join");
        mutableClock.advance(Duration.ofSeconds(40));
        queueFacade.pause();
        mutableClock.advance(Duration.ofMinutes(10));

        ban(ann).andExpect(status().isOk());

        queue(maimai)
                .andExpect(jsonPath("$.playing", empty()))
                .andExpect(jsonPath("$.offered", empty()))
                .andExpect(jsonPath("$.waiting[*].username", contains("bob")));
        assertThat(jdbcTemplate.queryForObject("SELECT played_seconds FROM queue_play", Long.class))
                .as("the time spent paused does not count")
                .isEqualTo(40L);

        queueFacade.resume();
        queue(maimai).andExpect(jsonPath("$.offered[*].username", contains("bob")));
    }

    @Test
    void banningWorksWithoutASession() throws Exception {
        queueFacade.endSession();

        ban(ann).andExpect(status().isOk());

        login(PASSWORD).andExpect(status().isConflict());
    }

    @Test
    void aBannedPlayerIsLoggedOutEverywhereAndCannotGetBackIn() throws Exception {
        String code = JsonPath.read(
                mockMvc.perform(post("/api/admin/users/" + ann.id() + "/password-reset-code")
                                .cookie(admin))
                        .andReturn()
                        .getResponse()
                        .getContentAsString(),
                "$.code");

        ban(ann);

        me(ann).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/authentication/refresh").cookie(ann.refresh()))
                .andExpect(status().isUnauthorized());
        login(PASSWORD)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(BANNED));
        // Only someone who knows the password learns about the ban.
        login("not-the-password").andExpect(status().isUnauthorized());
        // A code from before the ban does not open the account, nor change its password.
        mockMvc.perform(post("/api/authentication/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"username\":\"ann\",\"code\":\"%s\",\"newPassword\":\"another-password\"}", code)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(BANNED));
        unban(ann);
        login(PASSWORD).andExpect(status().isOk());
    }

    @Test
    void aBannedPlayerCannotBePutInAQueueAndKeepsTheirName() throws Exception {
        long maimai = activity("maimai", 1);
        ban(ann);

        for (String action : new String[] {"add", "set-playing"}) {
            mockMvc.perform(post("/api/admin/activities/" + maimai + "/queue/" + action + "/" + ann.id())
                            .cookie(admin))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.detail").value(BANNED));
        }
        mockMvc.perform(post("/api/authentication/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registrationJson("ANN", PASSWORD)))
                .andExpect(status().isConflict());
        mockMvc.perform(get("/api/admin/users").cookie(admin))
                .andExpect(jsonPath("$[?(@.bannedAt != null)].username", contains("ann")))
                .andExpect(jsonPath("$[?(@.bannedAt == null)].username", hasItem("bob")));
    }

    // Their request was let in just before the ban, then waited for the queue lock.
    @Test
    void aJoinThatWasAlreadyOnItsWayIsRefused() throws Exception {
        long maimai = activity("maimai", 1);
        ban(ann);

        assertThatThrownBy(() -> queueFacade.join(maimai, ann.id())).isInstanceOf(UserBannedException.class);

        assertThat(entriesOf(ann)).isZero();
    }

    // Another change to the account read it before the ban and is saved after it.
    @Test
    void aBanIsNotUndoneByAnotherChangeToTheAccount() {
        TransactionTemplate outer = new TransactionTemplate(transactionManager);
        TransactionTemplate separate = new TransactionTemplate(transactionManager);
        separate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        outer.executeWithoutResult(transaction -> {
            userCoreRepository.findById(ann.id());
            separate.executeWithoutResult(other -> banService.ban(ann.id()));
            userCoreRepository.updateDiscordUserId(ann.id(), "123456789012345678");
        });

        assertThat(userCoreRepository.findById(ann.id()).orElseThrow().isBanned())
                .isTrue();
        assertThat(userCoreRepository.findDiscordUserIdById(ann.id())).contains("123456789012345678");
    }

    @Test
    void afterAnUnbanThePlayerCanPlayAgainButIsInNoQueue() throws Exception {
        long maimai = activity("maimai", 1);
        play(ann, maimai);
        mutableClock.advance(Duration.ofSeconds(40));
        ban(ann);

        unban(ann).andExpect(status().isOk()).andExpect(jsonPath("$.bannedAt").value((Object) null));

        assertThat(entriesOf(ann)).isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM queue_play", Integer.class))
                .as("their play is kept")
                .isEqualTo(1);
        me(ann).andExpect(status().isOk());
        act(ann, maimai, "join").andExpect(jsonPath("$.offered[*].username", contains("ann")));
    }

    @Test
    void banningTwiceKeepsTheFirstDateAndUnbanningSomeoneNotBannedChangesNothing() throws Exception {
        String first = bannedAt(ban(ann));
        mutableClock.advance(Duration.ofMinutes(5));

        assertThat(bannedAt(ban(ann))).isEqualTo(first);
        unban(bob).andExpect(status().isOk());
        me(bob).andExpect(status().isOk());
    }

    @Test
    void anAdminCannotBeBannedAndOnlyAdminsBan() throws Exception {
        long adminId = jdbcTemplate.queryForObject("SELECT id FROM app_user WHERE username = 'test-admin'", Long.class);

        mockMvc.perform(post("/api/admin/users/" + adminId + "/ban").cookie(admin))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("An admin can't be banned"));
        for (String action : new String[] {"ban", "unban"}) {
            mockMvc.perform(post("/api/admin/users/" + bob.id() + "/" + action).cookie(ann.access()))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/admin/users/999999/" + action).cookie(admin))
                    .andExpect(status().isNotFound());
        }
        me(bob).andExpect(status().isOk());
    }

    private ResultActions ban(Player player) throws Exception {
        return mockMvc.perform(post("/api/admin/users/" + player.id() + "/ban").cookie(admin));
    }

    private ResultActions unban(Player player) throws Exception {
        return mockMvc.perform(
                post("/api/admin/users/" + player.id() + "/unban").cookie(admin));
    }

    private static String bannedAt(ResultActions response) throws Exception {
        return JsonPath.read(response.andReturn().getResponse().getContentAsString(), "$.bannedAt");
    }

    private ResultActions me(Player player) throws Exception {
        return mockMvc.perform(get("/api/users/me").cookie(player.access()));
    }

    private ResultActions login(String password) throws Exception {
        return mockMvc.perform(post("/api/authentication/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(credentialsJson("ann", password)));
    }

    private ResultActions queue(long activityId) throws Exception {
        return mockMvc.perform(get("/api/activities/" + activityId + "/queue").cookie(admin));
    }

    private int entriesOf(Player player) {
        return jdbcTemplate.queryForObject(
                "SELECT count(*) FROM queue_entry WHERE user_id = ?", Integer.class, player.id());
    }

    private void play(Player player, long activityId) throws Exception {
        act(player, activityId, "join");
        act(player, activityId, "accept").andExpect(status().isOk());
    }

    private ResultActions act(Player player, long activityId, String action) throws Exception {
        return mockMvc.perform(
                post("/api/activities/" + activityId + "/queue/" + action).cookie(player.access()));
    }

    private long activity(String name, int capacity) {
        return queueFacade
                .createActivity(ActivityBuilder.builder()
                        .name(name)
                        .capacity(capacity)
                        .minimumCycleSeconds(30)
                        .build())
                .id();
    }

    private Player player(String username) throws Exception {
        MockHttpServletResponse registration = registerPlayer(username, PASSWORD);
        return new Player(
                registeredPlayerId(registration),
                registration.getCookie("access_token"),
                registration.getCookie("refresh_token"));
    }

    private record Player(long id, Cookie access, Cookie refresh) {}
}

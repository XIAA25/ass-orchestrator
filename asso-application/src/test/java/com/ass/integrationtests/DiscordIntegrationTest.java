package com.ass.integrationtests;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ass.domain.queue.ActivityBuilder;
import com.ass.domain.queue.QueuePlayer;
import com.ass.facades.QueueFacade;
import com.ass.integrationtests.FakeDiscord.Message;
import com.ass.queue.QueueService;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

/** "It's your turn" as a Discord message, against a fake Discord. */
class DiscordIntegrationTest extends AbstractIntegrationTest {

    private static final FakeDiscord DISCORD = new FakeDiscord();
    private static final String ANNS_DISCORD_ID = "100000000000000001";
    private static final String BOBS_DISCORD_ID = "100000000000000002";
    private static final String BOBS_TURN = "It's your turn on maimai! You have 2 minutes to accept.";

    @DynamicPropertySource
    static void useFakeDiscord(DynamicPropertyRegistry registry) {
        registry.add("ass.discord.bot-token", () -> FakeDiscord.TOKEN);
        registry.add("ass.discord.api-url", DISCORD::url);
    }

    @Autowired
    private QueueFacade queueFacade;

    @Autowired
    private QueueService queueService;

    @Autowired
    private TransactionTemplate transactionTemplate;

    private long maimai;
    private Player ann;
    private Player bob;

    @BeforeEach
    void annAndBobGetMessages() throws Exception {
        DISCORD.reset();
        startSession();
        maimai = activity("maimai");
        ann = player("ann");
        bob = player("bob");
        saveDiscordId(ann, "\"" + ANNS_DISCORD_ID + "\"").andExpect(status().isNoContent());
        saveDiscordId(bob, "\"" + BOBS_DISCORD_ID + "\"").andExpect(status().isNoContent());
    }

    @Test
    void aPlayerGetsAMessageWhenASeatFreesUpButNotForATurnTheirOwnJoinGotThem() {
        annPlaysAndBobWaits();

        queueFacade.done(maimai, ann.id());

        // Only Bob's: Ann was offered her turn the moment she joined.
        expectMessages(new Message(BOBS_DISCORD_ID, BOBS_TURN));
    }

    @Test
    void anExpiredOfferTellsTheNextPlayer() {
        queueFacade.join(maimai, ann.id());
        queueFacade.join(maimai, bob.id());

        mutableClock.advance(Duration.ofSeconds(121));
        assertThat(queueService.expireNextTurnOffer()).isTrue();

        expectMessages(new Message(BOBS_DISCORD_ID, BOBS_TURN));
    }

    @Test
    void aPlayerTheAdminAddedGetsAMessageEvenForATurnAtOnce() {
        queueFacade.add(maimai, bob.id());

        expectMessages(new Message(BOBS_DISCORD_ID, BOBS_TURN));
    }

    @Test
    void aPlayerPlayingElsewhereIsToldTheirShorterTime() {
        long wacca = activity("wacca");
        queueFacade.join(wacca, bob.id());
        queueFacade.accept(wacca, bob.id());
        annPlaysAndBobWaits();

        queueFacade.done(maimai, ann.id());

        expectMessages(new Message(BOBS_DISCORD_ID, "It's your turn on maimai! You have 30 seconds to accept."));
    }

    @Test
    void aPlayerWhoTurnedMessagesOffGetsNone() throws Exception {
        saveDiscordId(bob, "null").andExpect(status().isNoContent());
        annPlaysAndBobWaits();

        queueFacade.done(maimai, ann.id());

        expectMessages();
    }

    @Test
    void aTurnThatIsRolledBackIsNotAnnounced() {
        annPlaysAndBobWaits();

        transactionTemplate.executeWithoutResult(transaction -> {
            queueFacade.done(maimai, ann.id());
            transaction.setRollbackOnly();
        });

        expectMessages();
    }

    @Test
    void discordRefusingAMessageChangesNothingInTheQueue() {
        DISCORD.answerWith(403);
        annPlaysAndBobWaits();

        queueFacade.done(maimai, ann.id());

        assertThat(queueFacade.getQueue(maimai).offered())
                .extracting(QueuePlayer::username)
                .containsExactly("bob");
        // The channel was refused, so no message followed, and nothing was retried.
        expectMessages();
    }

    @Test
    void aHangingDiscordDoesNotHoldUpTheQueue() {
        CountDownLatch release = DISCORD.hang();
        annPlaysAndBobWaits();

        queueFacade.done(maimai, ann.id());
        queueFacade.accept(maimai, bob.id());

        assertThat(DISCORD.messages()).isEmpty();
        release.countDown();
        expectMessages(new Message(BOBS_DISCORD_ID, BOBS_TURN));
    }

    @Test
    void theDiscordIdIsCheckedAndOnlyShownToItsOwner() throws Exception {
        discordSettings(ann)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.discordUserId").value(ANNS_DISCORD_ID));

        for (String invalid : List.of("\"ann#1234\"", "\"12345678901234\"", "\"\"", "\"12345678901234567890123456\"")) {
            saveDiscordId(ann, invalid)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail")
                            .value("A Discord user ID is a number of 15 to 25 digits, not a username"));
        }
        discordSettings(ann).andExpect(jsonPath("$.discordUserId").value(ANNS_DISCORD_ID));

        String everyUser = mockMvc.perform(get("/api/admin/users").cookie(adminAccessCookie()))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertThat(everyUser).contains("ann").doesNotContain(ANNS_DISCORD_ID).doesNotContain("discord");
        mockMvc.perform(get("/api/users/me/discord")).andExpect(status().isUnauthorized());
    }

    private void annPlaysAndBobWaits() {
        queueFacade.join(maimai, ann.id());
        queueFacade.accept(maimai, ann.id());
        queueFacade.join(maimai, bob.id());
    }

    /** Exactly these messages, and no other within a moment (they are sent in the background). */
    private static void expectMessages(Message... expected) {
        await().atMost(Duration.ofSeconds(5)).until(() -> DISCORD.messages().size() >= expected.length);
        await().during(Duration.ofMillis(500))
                .atMost(Duration.ofSeconds(2))
                .untilAsserted(() -> assertThat(DISCORD.messages()).containsExactly(expected));
    }

    private ResultActions discordSettings(Player player) throws Exception {
        return mockMvc.perform(get("/api/users/me/discord").cookie(player.cookie()));
    }

    private ResultActions saveDiscordId(Player player, String jsonValue) throws Exception {
        return mockMvc.perform(put("/api/users/me/discord")
                .cookie(player.cookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"discordUserId\":" + jsonValue + "}"));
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

    private Player player(String username) throws Exception {
        MockHttpServletResponse registration = registerPlayer(username, "player-password");
        return new Player(registeredPlayerId(registration), registration.getCookie("access_token"));
    }

    private record Player(long id, Cookie cookie) {}
}

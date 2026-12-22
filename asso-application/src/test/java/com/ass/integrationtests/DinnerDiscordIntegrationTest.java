package com.ass.integrationtests;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.ass.domain.dinner.DinnerSettingsBuilder;
import com.ass.domain.dinner.RestaurantBuilder;
import com.ass.facades.DinnerFacade;
import com.ass.integrationtests.FakeDiscord.Message;
import java.sql.Timestamp;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Who is told about dinner on Discord, and what, against a fake Discord. */
class DinnerDiscordIntegrationTest extends AbstractIntegrationTest {

    private static final FakeDiscord DISCORD = new FakeDiscord();
    private static final String VOTE = "Dinner time! Vote for a restaurant. You have 30 minutes.";

    @DynamicPropertySource
    static void useFakeDiscord(DynamicPropertyRegistry registry) {
        registry.add("ass.discord.bot-token", () -> FakeDiscord.TOKEN);
        registry.add("ass.discord.api-url", DISCORD::url);
    }

    @Autowired
    private DinnerFacade dinnerFacade;

    private long ann;
    private long bob;
    private long cid;
    private long pizza;
    private long sushi;
    private long thai;

    @BeforeEach
    void threePlayersWithDiscord() throws Exception {
        DISCORD.reset();
        ann = playerSeen("ann", "100000000000000001", Duration.ofMinutes(5));
        bob = playerSeen("bob", "100000000000000002", Duration.ofMinutes(30));
        cid = playerSeen("cid", "100000000000000003", Duration.ofMinutes(31));
        pizza = restaurant("Pizza");
        sushi = restaurant("Sushi");
        thai = restaurant("Thai");
    }

    @Test
    void onlyPlayersSeenInTheLastHalfHourAreAskedToVote() throws Exception {
        playerSeen("dee", null, Duration.ZERO);
        long eve = playerSeen("eve", "100000000000000005", Duration.ZERO);
        jdbcTemplate.update("UPDATE app_user SET banned_at = now() WHERE id = ?", eve);

        dinnerFacade.startPoll();

        expectMessages(new Message("100000000000000001", VOTE), new Message("100000000000000002", VOTE));
    }

    @Test
    void whoeverVotedIsToldWhereToOrderWithEveryRestaurantsPoints() throws Exception {
        dinnerFacade.updateSettings(DinnerSettingsBuilder.builder()
                .votingMinutes(30)
                .orderingMinutes(45)
                .build());
        dinnerFacade.startPoll();
        dinnerFacade.vote(cid, List.of(sushi, thai, pizza));
        dinnerFacade.vote(ann, List.of(sushi, thai));
        dinnerFacade.vote(bob, List.of(pizza));
        dinnerFacade.optOut(bob);
        expectMessages(new Message("100000000000000001", VOTE), new Message("100000000000000002", VOTE));
        DISCORD.reset();

        dinnerFacade.closeVoting();

        String order =
                "Dinner: you can order from Sushi or Thai. You have 45 minutes.\nPoints: Sushi 6, Thai 4, Pizza 1";
        expectMessages(new Message("100000000000000001", order), new Message("100000000000000003", order));
    }

    @Test
    void aHiddenPollOpensOrderingQuietly() throws Exception {
        dinnerFacade.startPoll();
        dinnerFacade.vote(ann, List.of(sushi));
        expectMessages(new Message("100000000000000001", VOTE), new Message("100000000000000002", VOTE));
        DISCORD.reset();
        dinnerFacade.setHidden(true);

        dinnerFacade.closeVoting();

        expectMessages();
    }

    private static void expectMessages(Message... expected) {
        await().atMost(Duration.ofSeconds(5)).until(() -> DISCORD.messages().size() >= expected.length);
        await().during(Duration.ofMillis(500))
                .atMost(Duration.ofSeconds(2))
                .untilAsserted(() -> assertThat(DISCORD.messages()).containsExactlyInAnyOrder(expected));
    }

    private long playerSeen(String username, String discordUserId, Duration ago) throws Exception {
        long id = registeredPlayerId(registerPlayer(username, "player-password"));
        jdbcTemplate.update(
                "UPDATE app_user SET discord_user_id = ?, last_seen_at = ? WHERE id = ?",
                discordUserId,
                Timestamp.from(mutableClock.instant().minus(ago)),
                id);
        return id;
    }

    private long restaurant(String name) {
        return dinnerFacade
                .createRestaurant(
                        RestaurantBuilder.builder().name(name).enabled(true).build())
                .id();
    }
}

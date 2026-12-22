package com.ass.integrationtests;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ass.domain.queue.ActivityBuilder;
import com.ass.facades.QueueFacade;
import jakarta.persistence.EntityManagerFactory;
import jakarta.servlet.http.Cookie;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletResponse;

class BoardIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private QueueFacade queueFacade;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Test
    void theBoardShowsEveryActivityThatIsOnWithItsQueueInOneResponse() throws Exception {
        startSession();
        long wacca = activity("wacca", 2);
        long maimai = activity("maimai", 1);
        long hidden = activity("hidden", 1);
        queueFacade.updateActivity(
                hidden,
                ActivityBuilder.builder()
                        .name("hidden")
                        .capacity(1)
                        .minimumCycleSeconds(0)
                        .enabled(false)
                        .build());
        Player ann = player("ann");
        Player bob = player("bob");
        queueFacade.join(maimai, ann.id());
        queueFacade.accept(maimai, ann.id());
        queueFacade.join(maimai, bob.id());

        mockMvc.perform(get("/api/board").cookie(bob.cookie()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.now").isString())
                .andExpect(jsonPath("$.pausedSince").doesNotExist())
                .andExpect(jsonPath("$.session.running").value(true))
                .andExpect(jsonPath("$.queueSettings.turnOfferSeconds").value(120))
                .andExpect(jsonPath("$.queueSettings.crossActivityTurnOfferSeconds")
                        .value(30))
                .andExpect(jsonPath("$.queueSettings.courtesyCooldownSeconds").value(10))
                .andExpect(jsonPath("$.queueSettings.maxCatchUpCycles").value(1))
                .andExpect(jsonPath("$.activities[*].name", contains("maimai", "wacca")))
                .andExpect(jsonPath("$.activities[0].id").value(maimai))
                .andExpect(jsonPath("$.activities[0].capacity").value(1))
                .andExpect(jsonPath("$.activities[0].playing[*].username", contains("ann")))
                .andExpect(jsonPath("$.activities[0].playing[0].playStartedAt").isString())
                .andExpect(jsonPath("$.activities[0].waiting[*].username", contains("bob")))
                .andExpect(jsonPath("$.activities[0].waiting[0].cycles").value(0))
                .andExpect(jsonPath("$.activities[1].id").value(wacca))
                .andExpect(jsonPath("$.activities[1].playing", empty()));
    }

    @Test
    void theBoardCarriesEachActivitysCyclesAndFairnessCredit() throws Exception {
        startSession();
        long maimai = activity("maimai", 1);
        Player ann = player("ann");
        Player bob = player("bob");
        Player nora = player("nora");
        // Ann and Bob take turns until each has 3 cycles; Ann is on the seat again.
        queueFacade.join(maimai, ann.id());
        queueFacade.accept(maimai, ann.id());
        queueFacade.join(maimai, bob.id());
        long playing = ann.id();
        long waiting = bob.id();
        for (int play = 0; play < 6; play++) {
            queueFacade.done(maimai, playing);
            queueFacade.accept(maimai, waiting);
            queueFacade.join(maimai, playing);
            long previous = playing;
            playing = waiting;
            waiting = previous;
        }
        queueFacade.join(maimai, nora.id()); // pace 3: counted as 2, so 2 forgiven

        mockMvc.perform(get("/api/board").cookie(nora.cookie()))
                .andExpect(jsonPath("$.activities[0].playing[0].cycles").value(3))
                .andExpect(jsonPath("$.activities[0].waiting[*].username", contains("nora", "bob")))
                .andExpect(jsonPath("$.activities[0].waiting[0].forgivenCycles").value(2))
                .andExpect(jsonPath("$.activities[0].waiting[0].catchUps").value(1))
                .andExpect(jsonPath("$.activities[0].waiting[1].cycles").value(3));
    }

    @Test
    void withoutASessionTheBoardShowsTheActivitiesAndNoSession() throws Exception {
        activity("maimai", 1);
        Player ann = player("ann");

        mockMvc.perform(get("/api/board").cookie(ann.cookie()))
                .andExpect(jsonPath("$.session").doesNotExist())
                .andExpect(jsonPath("$.activities[*].name", contains("maimai")));
        mockMvc.perform(get("/api/board")).andExpect(status().isUnauthorized());
    }

    @Test
    void theNumberOfQueriesDoesNotGrowWithActivitiesOrPlayers() throws Exception {
        startSession();
        Player viewer = player("viewer");
        populate(2, 1);
        // The first request of a minute also notes that the viewer is there: one statement more, whatever the size.
        statementsForOneBoardRequest(viewer.cookie());
        long small = statementsForOneBoardRequest(viewer.cookie());

        populate(8, 3);
        long large = statementsForOneBoardRequest(viewer.cookie());

        assertThat(large).isEqualTo(small);
        // 10 statements: the login check, then session, entries, names, cycles, credits, activities, the
        // player's order, pause and settings. The bound only guards against a quiet regression; equality is the real
        // check.
        assertThat(small).isLessThanOrEqualTo(10);
    }

    /** Adds activities, each with one player playing and the others waiting. */
    private void populate(int activities, int waitingPerActivity) throws Exception {
        for (int index = 0; index < activities; index++) {
            long activityId = activity("a" + System.nanoTime(), 1);
            Player playing = player("p" + System.nanoTime() % 1_000_000_000);
            queueFacade.join(activityId, playing.id());
            queueFacade.accept(activityId, playing.id());
            for (int waiting = 0; waiting < waitingPerActivity; waiting++) {
                queueFacade.join(
                        activityId,
                        player("w" + System.nanoTime() % 1_000_000_000).id());
            }
        }
    }

    private long statementsForOneBoardRequest(Cookie cookie) throws Exception {
        Statistics statistics =
                entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();
        mockMvc.perform(get("/api/board").cookie(cookie)).andExpect(status().isOk());
        return statistics.getPrepareStatementCount();
    }

    private long activity(String name, int capacity) {
        return queueFacade
                .createActivity(ActivityBuilder.builder()
                        .name(name)
                        .capacity(capacity)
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

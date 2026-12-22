package com.ass.integrationtests;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ass.domain.queue.ActivityBuilder;
import com.ass.domain.queue.QueuePlayer;
import com.ass.facades.QueueFacade;
import jakarta.servlet.http.Cookie;
import java.util.Arrays;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.ResultActions;

/** Each player's own order of the activities (queue spec Q-D6): what the board shows, never who gets a seat. */
class ActivityOrderIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private QueueFacade queueFacade;

    private Player ann;
    private long maimai;
    private long sdvx;
    private long wacca;

    @BeforeEach
    void createActivitiesAndPlayer() throws Exception {
        maimai = activity("maimai");
        sdvx = activity("sdvx");
        wacca = activity("wacca");
        ann = player("ann");
    }

    @Test
    void eachPlayerSeesTheActivitiesInTheirOwnOrder() throws Exception {
        Player bob = player("bob");

        saveOrder(ann, wacca, maimai, sdvx).andExpect(status().isNoContent());

        expectBoard(ann, "wacca", "maimai", "sdvx");
        expectBoard(bob, "maimai", "sdvx", "wacca");
    }

    @Test
    void savingAgainReplacesTheOrderAndAnEmptyOneGoesBackToSortedByName() throws Exception {
        saveOrder(ann, wacca, maimai, sdvx);
        saveOrder(ann, sdvx, wacca, maimai).andExpect(status().isNoContent());
        expectBoard(ann, "sdvx", "wacca", "maimai");

        saveOrder(ann).andExpect(status().isNoContent());
        expectBoard(ann, "maimai", "sdvx", "wacca");
    }

    @Test
    void activitiesWithoutAPlaceComeLastSortedByName() throws Exception {
        saveOrder(ann, wacca, sdvx, maimai);
        activity("chunithm");
        activity("beatmania");

        expectBoard(ann, "wacca", "sdvx", "maimai", "beatmania", "chunithm");
    }

    @Test
    void anActivitySwitchedOffAndOnAgainKeepsItsPlace() throws Exception {
        saveOrder(ann, wacca, sdvx, maimai);

        setEnabled(sdvx, "sdvx", false);
        expectBoard(ann, "wacca", "maimai");
        setEnabled(sdvx, "sdvx", true);
        expectBoard(ann, "wacca", "sdvx", "maimai");
    }

    @Test
    void anOrderWithADuplicateAnUnknownOrAMissingActivityIsRefusedAndChangesNothing() throws Exception {
        saveOrder(ann, wacca, sdvx, maimai);

        saveOrder(ann, maimai, maimai)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("An activity can only have one place in the order"));
        saveOrder(ann, maimai, 999_999L).andExpect(status().isNotFound());
        saveOrder(ann.cookie(), "{\"activityIds\":[null]}").andExpect(status().isBadRequest());
        saveOrder(ann.cookie(), "{}").andExpect(status().isBadRequest());

        expectBoard(ann, "wacca", "sdvx", "maimai");
    }

    @Test
    void theOrderCanBeSavedWhileTheQueuesArePaused() throws Exception {
        startSession();
        queueFacade.pause();

        saveOrder(ann, wacca, maimai, sdvx).andExpect(status().isNoContent());

        expectBoard(ann, "wacca", "maimai", "sdvx");
    }

    // Ann waits on maimai and wacca. Both seats free up while she holds an offer on sdvx; when she declines it, she
    // can get one of the two: the first by name, whatever her own order says.
    @Test
    void aPlayersOrderNeverDecidesWhichSeatTheyAreOffered() throws Exception {
        startSession();
        saveOrder(ann, wacca, sdvx, maimai);
        Player bob = player("bob");
        Player cid = player("cid");
        queueFacade.setPlaying(maimai, bob.id());
        queueFacade.setPlaying(wacca, cid.id());
        queueFacade.join(maimai, ann.id());
        queueFacade.join(wacca, ann.id());
        queueFacade.join(sdvx, ann.id());
        queueFacade.done(maimai, bob.id());
        queueFacade.done(wacca, cid.id());

        queueFacade.leave(sdvx, ann.id());

        assertThat(queueFacade.getQueue(maimai).offered())
                .extracting(QueuePlayer::username)
                .containsExactly("ann");
        assertThat(queueFacade.getQueue(wacca).offered()).isEmpty();
    }

    private void expectBoard(Player player, String... names) throws Exception {
        mockMvc.perform(get("/api/board").cookie(player.cookie()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activities[*].name", contains(names)));
    }

    private ResultActions saveOrder(Player player, Long... activityIds) throws Exception {
        return saveOrder(player.cookie(), String.format("{\"activityIds\":%s}", Arrays.toString(activityIds)));
    }

    private ResultActions saveOrder(Cookie cookie, String json) throws Exception {
        return mockMvc.perform(put("/api/activities/order")
                .cookie(cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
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

    private void setEnabled(long id, String name, boolean enabled) {
        queueFacade.updateActivity(
                id,
                ActivityBuilder.builder()
                        .name(name)
                        .capacity(1)
                        .minimumCycleSeconds(0)
                        .enabled(enabled)
                        .build());
    }

    private Player player(String username) throws Exception {
        MockHttpServletResponse registration = registerPlayer(username, "player-password");
        return new Player(registeredPlayerId(registration), registration.getCookie("access_token"));
    }

    private record Player(long id, Cookie cookie) {}
}

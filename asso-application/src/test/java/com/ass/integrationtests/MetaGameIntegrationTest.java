package com.ass.integrationtests;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** Switching the meta-game on and off after registration (accounts spec, Au-D7). */
class MetaGameIntegrationTest extends AbstractIntegrationTest {

    @Test
    void aPlayerSwitchesItOffAndOnAgain() throws Exception {
        Cookie player = playerAccessCookie();
        expectOptIn(player, true);

        switchTo(player, "false").andExpect(status().isNoContent());
        expectOptIn(player, false);

        switchTo(player, "true").andExpect(status().isNoContent());
        expectOptIn(player, true);
    }

    @Test
    void switchingItOffTwiceKeepsItOff() throws Exception {
        Cookie player = playerAccessCookie();

        switchTo(player, "false").andExpect(status().isNoContent());
        switchTo(player, "false").andExpect(status().isNoContent());

        expectOptIn(player, false);
    }

    @Test
    void itOnlyChangesOnesOwnChoice() throws Exception {
        Cookie player = playerAccessCookie();
        Cookie other = registerPlayer("other-player", "player-password").getCookie("access_token");

        switchTo(player, "false").andExpect(status().isNoContent());

        expectOptIn(other, true);
    }

    @Test
    void anAdminCanSwitchItToo() throws Exception {
        Cookie admin = adminAccessCookie();

        switchTo(admin, "false").andExpect(status().isNoContent());

        expectOptIn(admin, false);
    }

    @Test
    void aMissingChoiceIsRefusedAndChangesNothing() throws Exception {
        Cookie player = playerAccessCookie();

        switchTo(player, "null").andExpect(status().isBadRequest());

        expectOptIn(player, true);
    }

    @Test
    void itNeedsALogin() throws Exception {
        mockMvc.perform(put("/api/users/me/meta-game")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"metaGameOptIn\":false}"))
                .andExpect(status().isUnauthorized());
    }

    private ResultActions switchTo(Cookie cookie, String metaGameOptIn) throws Exception {
        return mockMvc.perform(put("/api/users/me/meta-game")
                .cookie(cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(String.format("{\"metaGameOptIn\":%s}", metaGameOptIn)));
    }

    private void expectOptIn(Cookie cookie, boolean expected) throws Exception {
        mockMvc.perform(get("/api/users/me").cookie(cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metaGameOptIn").value(expected));
    }
}

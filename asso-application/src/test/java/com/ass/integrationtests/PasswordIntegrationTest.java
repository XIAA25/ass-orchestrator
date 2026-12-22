package com.ass.integrationtests;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.Locale;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.ResultActions;

/** Changing one's password, and setting a new one with a code from the admin (accounts spec, Au-D5). */
class PasswordIntegrationTest extends AbstractIntegrationTest {

    private static final String OLD = "old-password";
    private static final String NEW = "new-password";
    private static final String CODE_REFUSED =
            "The username or the code is not right, or the code has expired. Ask the admin for a new one";

    private Cookie ann;
    private long annId;

    @BeforeEach
    void registerAnn() throws Exception {
        MockHttpServletResponse registration = registerPlayer("ann", OLD);
        ann = registration.getCookie("access_token");
        annId = registeredPlayerId(registration);
    }

    @Test
    void aPlayerChangesTheirPasswordWithTheCurrentOne() throws Exception {
        change(OLD, NEW).andExpect(status().isNoContent());

        login(OLD).andExpect(status().isUnauthorized());
        login(NEW).andExpect(status().isOk());
        // Au-D5: devices that are logged in stay logged in.
        mockMvc.perform(get("/api/users/me").cookie(ann)).andExpect(status().isOk());
    }

    @Test
    void aWrongCurrentPasswordOrATooShortNewOneChangesNothing() throws Exception {
        change("not-the-password", NEW)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Your current password is not right"));
        change(OLD, "short").andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/users/me/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"" + OLD + "\",\"newPassword\":\"" + NEW + "\"}"))
                .andExpect(status().isUnauthorized());

        login(OLD).andExpect(status().isOk());
    }

    @Test
    void theAdminsCodeSetsANewPasswordLogsInAndWorksOnce() throws Exception {
        String code = createCode();
        assertThat(code).matches("[A-HJKMNP-TV-Z2-9]{4}-[A-HJKMNP-TV-Z2-9]{4}");
        assertThat(jdbcTemplate.queryForObject(
                        "SELECT password_reset_code_hash FROM app_user WHERE id = ?", String.class, annId))
                .startsWith("$2")
                .doesNotContain(code);

        // Typed the way people type: another case, a space instead of the dash.
        Cookie accessCookie = reset("ANN", code.toLowerCase(Locale.ROOT).replace('-', ' '), NEW)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("ann"))
                .andReturn()
                .getResponse()
                .getCookie("access_token");

        mockMvc.perform(get("/api/users/me").cookie(accessCookie)).andExpect(status().isOk());
        login(OLD).andExpect(status().isUnauthorized());
        login(NEW).andExpect(status().isOk());
        reset("ann", code, "another-password").andExpect(status().isBadRequest());
        login(NEW).andExpect(status().isOk());
    }

    @Test
    void aWrongExpiredReplacedOrOutdatedCodeGetsTheSameAnswerAsAnUnknownPlayer() throws Exception {
        expectRefused(reset("ann", "AAAA-AAAA", NEW)); // no code was created yet
        String replaced = createCode();
        String code = createCode();
        expectRefused(reset("ann", replaced, NEW));
        expectRefused(reset("ann", "", NEW));
        expectRefused(reset("nobody", code, NEW));

        mutableClock.advance(Duration.ofMinutes(61));
        expectRefused(reset("ann", code, NEW));
        mutableClock.reset();

        String outdated = createCode();
        change(OLD, "chosen-by-ann").andExpect(status().isNoContent());
        expectRefused(reset("ann", outdated, NEW));
        login("chosen-by-ann").andExpect(status().isOk());
    }

    @Test
    void aTooShortNewPasswordDoesNotUseUpTheCode() throws Exception {
        String code = createCode();
        reset("ann", code, "short").andExpect(status().isBadRequest());
        reset("ann", code, NEW).andExpect(status().isOk());
    }

    @Test
    void onlyAnAdminCreatesCodes() throws Exception {
        String path = "/api/admin/users/" + annId + "/password-reset-code";
        mockMvc.perform(post(path).cookie(ann)).andExpect(status().isForbidden());
        mockMvc.perform(post(path)).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/admin/users/999999/password-reset-code").cookie(adminAccessCookie()))
                .andExpect(status().isNotFound());
    }

    private Cookie admin;

    private String createCode() throws Exception {
        if (admin == null) {
            admin = adminAccessCookie();
        }
        return JsonPath.read(
                mockMvc.perform(post("/api/admin/users/" + annId + "/password-reset-code")
                                .cookie(admin))
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getContentAsString(),
                "$.code");
    }

    private static void expectRefused(ResultActions reset) throws Exception {
        reset.andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value(CODE_REFUSED));
    }

    private ResultActions login(String password) throws Exception {
        return mockMvc.perform(post("/api/authentication/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(credentialsJson("ann", password)));
    }

    private ResultActions change(String currentPassword, String newPassword) throws Exception {
        return mockMvc.perform(put("/api/users/me/password")
                .cookie(ann)
                .contentType(MediaType.APPLICATION_JSON)
                .content(String.format(
                        "{\"currentPassword\":\"%s\",\"newPassword\":\"%s\"}", currentPassword, newPassword)));
    }

    private ResultActions reset(String username, String code, String newPassword) throws Exception {
        return mockMvc.perform(post("/api/authentication/reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(String.format(
                        "{\"username\":\"%s\",\"code\":\"%s\",\"newPassword\":\"%s\"}", username, code, newPassword)));
    }
}

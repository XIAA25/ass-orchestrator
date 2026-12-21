package com.ass.integrationtests;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockCookie;
import org.springframework.mock.web.MockHttpServletResponse;

class AuthenticationIntegrationTest extends AbstractIntegrationTest {

    private static final String PASSWORD = "correct-horse";

    @Test
    void registerCreatesAPlayerLogsThemInAndStoresOnlyAHash() throws Exception {
        MockHttpServletResponse response = mockMvc.perform(post("/api/authentication/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registrationJson("Player1", PASSWORD)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.username").value("Player1"))
                .andExpect(jsonPath("$.role").value("PLAYER"))
                .andExpect(jsonPath("$.gachaOptIn").value(true))
                .andExpect(jsonPath("$.achievementsOptIn").value(false))
                .andReturn()
                .getResponse();

        MockCookie accessCookie = (MockCookie) response.getCookie("access_token");
        assertThat(accessCookie.isHttpOnly()).isTrue();
        assertThat(accessCookie.getSameSite()).isEqualTo("Lax");
        assertThat(accessCookie.getPath()).isEqualTo("/");
        assertThat(response.getCookie("refresh_token").getPath()).isEqualTo("/api/authentication");

        String storedHash = jdbcTemplate.queryForObject(
                "SELECT password_hash FROM app_user WHERE username = 'Player1'", String.class);
        assertThat(storedHash).startsWith("$2").doesNotContain(PASSWORD);
    }

    @Test
    void registerRejectsAUsernameTakenInAnotherCase() throws Exception {
        registerPlayer("Player1", PASSWORD);

        mockMvc.perform(post("/api/authentication/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registrationJson("player1", PASSWORD)))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Username 'player1' is already taken"));
    }

    @Test
    void registerRejectsInvalidUsernamePasswordAndMissingFields() throws Exception {
        mockMvc.perform(post("/api/authentication/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registrationJson("no spaces", PASSWORD)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/authentication/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registrationJson("player1", "short")))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/authentication/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
        // Both opt-in choices are required.
        mockMvc.perform(post("/api/authentication/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentialsJson("player1", PASSWORD)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Invalid request content."));

        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM app_user", Integer.class))
                .isZero();
    }

    @Test
    void loginIsCaseInsensitiveOnTheUsernameAndSetsCookies() throws Exception {
        registerPlayer("Player1", PASSWORD);

        MockHttpServletResponse response = mockMvc.perform(post("/api/authentication/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentialsJson("PLAYER1", PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("Player1"))
                .andReturn()
                .getResponse();

        assertThat(response.getCookie("access_token")).isNotNull();
        assertThat(response.getCookie("refresh_token")).isNotNull();
    }

    @Test
    void wrongPasswordAndUnknownUsernameGetTheSameAnswer() throws Exception {
        registerPlayer("player1", PASSWORD);

        String wrongPassword = mockMvc.perform(post("/api/authentication/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentialsJson("player1", "wrong-password")))
                .andExpect(status().isUnauthorized())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String unknownUser = mockMvc.perform(post("/api/authentication/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentialsJson("nobody", "wrong-password")))
                .andExpect(status().isUnauthorized())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(unknownUser).isEqualTo(wrongPassword.replace("player1", "nobody"));
    }

    @Test
    void currentUserRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void currentUserIsTheOneFromTheAccessCookie() throws Exception {
        Cookie accessCookie = registerPlayer("player1", PASSWORD).getCookie("access_token");

        mockMvc.perform(get("/api/users/me").cookie(accessCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("player1"))
                .andExpect(jsonPath("$.role").value("PLAYER"));
    }

    @Test
    void refreshTokenIsNotAcceptedAsAccessToken() throws Exception {
        String refreshToken =
                registerPlayer("player1", PASSWORD).getCookie("refresh_token").getValue();

        mockMvc.perform(get("/api/users/me").cookie(new Cookie("access_token", refreshToken)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refreshIssuesANewPairOfCookies() throws Exception {
        Cookie refreshCookie = registerPlayer("player1", PASSWORD).getCookie("refresh_token");

        MockHttpServletResponse response = mockMvc.perform(
                        post("/api/authentication/refresh").cookie(refreshCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("player1"))
                .andReturn()
                .getResponse();

        mockMvc.perform(get("/api/users/me").cookie(response.getCookie("access_token")))
                .andExpect(status().isOk());
        assertThat(response.getCookie("refresh_token")).isNotNull();
    }

    @Test
    void refreshWithoutCookieIsRejected() throws Exception {
        mockMvc.perform(post("/api/authentication/refresh")).andExpect(status().isUnauthorized());
    }

    @Test
    void logoutExpiresBothCookies() throws Exception {
        MockHttpServletResponse response = mockMvc.perform(post("/api/authentication/logout"))
                .andExpect(status().isNoContent())
                .andReturn()
                .getResponse();

        assertThat(response.getCookie("access_token").getMaxAge()).isZero();
        assertThat(response.getCookie("refresh_token").getMaxAge()).isZero();
    }

    @Test
    void tokensOfADeletedUserStopWorkingImmediately() throws Exception {
        MockHttpServletResponse registration = registerPlayer("player1", PASSWORD);
        jdbcTemplate.update("DELETE FROM app_user");

        mockMvc.perform(get("/api/users/me").cookie(registration.getCookie("access_token")))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/authentication/refresh").cookie(registration.getCookie("refresh_token")))
                .andExpect(status().isUnauthorized());
    }
}

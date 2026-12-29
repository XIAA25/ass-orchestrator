package com.ass.integrationtests;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ass.App;
import com.ass.domain.user.UserRegistrationBuilder;
import com.ass.facades.QueueFacade;
import com.ass.services.UserService;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest(classes = App.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestClockConfig.class)
public abstract class AbstractIntegrationTest {

    // One container for the whole test run, shared by every test class; Testcontainers removes it afterwards.
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine");

    static {
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void registerDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @Autowired
    protected MutableClock mutableClock;

    @Autowired
    private UserService userService;

    @Autowired
    private QueueFacade queueFacadeForSessions;

    @BeforeEach
    void resetClock() {
        mutableClock.reset();
    }

    // Every table a test can write to, in reverse foreign-key order.
    @AfterEach
    void deleteTestData() {
        jdbcTemplate.update("DELETE FROM queue_play");
        jdbcTemplate.update("DELETE FROM queue_entry");
        jdbcTemplate.update("DELETE FROM queue_cooldown");
        jdbcTemplate.update("DELETE FROM queue_fairness_credit");
        jdbcTemplate.update("DELETE FROM queue_activity_order");
        jdbcTemplate.update("DELETE FROM queue_arcade_session");
        // queue_state keeps its single row: only the pause is reset.
        jdbcTemplate.update("UPDATE queue_state SET paused_since = NULL");
        jdbcTemplate.update("DELETE FROM queue_activity");
        // The branding keeps its single row: it is reset to the defaults of migration V7.
        jdbcTemplate.update(
                "UPDATE branding SET player_address = NULL, name = 'Arcade Scheduling System', primary_color = '#2563eb',"
                        + " secondary_color = '#5b4bff', currency_name = 'coins',"
                        + " logo_image_id = NULL");
        jdbcTemplate.update("DELETE FROM gacha_gift");
        jdbcTemplate.update("DELETE FROM gacha_free_pull");
        jdbcTemplate.update("DELETE FROM gacha_waiting_creation");
        jdbcTemplate.update("DELETE FROM gacha_owned_item");
        jdbcTemplate.update("UPDATE gacha_settings SET pull_price = 100, max_waiting_creations = 10,"
                + " prestige_bonus_percent = 1, max_bonus_prestiges = 200,"
                + " nsfw_pictures_allowed = FALSE");
        jdbcTemplate.update("DELETE FROM gacha_item");
        jdbcTemplate.update("DELETE FROM image");
        // The queue settings keep their single row: they are reset to the defaults of migration V9.
        jdbcTemplate.update("UPDATE queue_settings SET turn_offer_seconds = 120,"
                + " cross_activity_turn_offer_seconds = 30, courtesy_cooldown_seconds = 10, max_catch_up_cycles = 1,"
                + " coins_per_cycle = 100");
        jdbcTemplate.update("DELETE FROM dinner_response");
        jdbcTemplate.update("DELETE FROM dinner_option");
        jdbcTemplate.update("DELETE FROM dinner_poll");
        jdbcTemplate.update("DELETE FROM dinner_restaurant");
        // The dinner settings keep their single row: they are reset to the defaults of migration V14.
        jdbcTemplate.update("UPDATE dinner_settings SET voting_minutes = 30, ordering_minutes = 30");
        jdbcTemplate.update("DELETE FROM currency_transaction");
        jdbcTemplate.update("DELETE FROM achievement_unlock");
        jdbcTemplate.update("DELETE FROM achievement_prestige");
        // The achievement settings keep their single row: they are reset to the defaults of migration V17.
        jdbcTemplate.update("UPDATE achievement_settings SET prestige_threshold = 8, prestige_reward = 500");
        jdbcTemplate.update("DELETE FROM achievement_level");
        jdbcTemplate.update("DELETE FROM achievement_rule");
        jdbcTemplate.update("DELETE FROM app_user");
    }

    /** Queue actions only work while a session runs: queue tests start one before each test. */
    protected void startSession() {
        queueFacadeForSessions.startSession();
    }

    /** Creates an admin and returns the access-token cookie of its login. */
    protected Cookie adminAccessCookie() throws Exception {
        userService.createAdmin(UserRegistrationBuilder.builder()
                .username("test-admin")
                .password("admin-password")
                .metaGameOptIn(true)
                .build());
        return mockMvc.perform(post("/api/authentication/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentialsJson("test-admin", "admin-password")))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getCookie("access_token");
    }

    /** Registers a player and returns the access-token cookie set by the registration. */
    protected Cookie playerAccessCookie() throws Exception {
        return registerPlayer("test-player", "player-password").getCookie("access_token");
    }

    protected MockHttpServletResponse registerPlayer(String username, String password) throws Exception {
        return mockMvc.perform(post("/api/authentication/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registrationJson(username, password)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse();
    }

    /** The id of the player created by a registration response. */
    protected static long registeredPlayerId(MockHttpServletResponse registration) throws Exception {
        return ((Number) JsonPath.read(registration.getContentAsString(), "$.id")).longValue();
    }

    protected static String registrationJson(String username, String password) {
        return String.format("{\"username\":\"%s\",\"password\":\"%s\",\"metaGameOptIn\":true}", username, password);
    }

    protected static String credentialsJson(String username, String password) {
        return String.format("{\"username\":\"%s\",\"password\":\"%s\"}", username, password);
    }
}

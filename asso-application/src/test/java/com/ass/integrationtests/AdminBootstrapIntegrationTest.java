package com.ass.integrationtests;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.services.AdminBootstrapService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = {"ass.admin.username=Root", "ass.admin.password=root-password"})
class AdminBootstrapIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private AdminBootstrapService adminBootstrapService;

    @Test
    void createsTheAdminOnceWithBothOptIns() {
        jdbcTemplate.update("DELETE FROM app_user");

        adminBootstrapService.ensureAdminExists();
        adminBootstrapService.ensureAdminExists();

        assertThat(jdbcTemplate.queryForList(
                        "SELECT role, gacha_opt_in, achievements_opt_in FROM app_user WHERE username = 'Root'"))
                .singleElement()
                .satisfies(row -> {
                    assertThat(row.get("role")).isEqualTo("ADMIN");
                    assertThat(row.get("gacha_opt_in")).isEqualTo(true);
                    assertThat(row.get("achievements_opt_in")).isEqualTo(true);
                });
    }

    @Test
    void leavesAnExistingUserWithThatNameUnchanged() throws Exception {
        jdbcTemplate.update("DELETE FROM app_user");
        registerPlayer("root", "player-password");

        adminBootstrapService.ensureAdminExists();

        assertThat(jdbcTemplate.queryForList("SELECT role FROM app_user WHERE lower(username) = 'root'", String.class))
                .containsExactly("PLAYER");
    }
}

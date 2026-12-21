package com.ass.integrationtests;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.sql.Timestamp;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class ActivityIntegrationTest extends AbstractIntegrationTest {

    private static final String ADMIN_ACTIVITIES = "/api/admin/activities";

    @Test
    void adminCreatesAnActivityThatStartsOn() throws Exception {
        Cookie admin = adminAccessCookie();

        mockMvc.perform(post(ADMIN_ACTIVITIES)
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson("  maimai ", 2, 60)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("maimai"))
                .andExpect(jsonPath("$.capacity").value(2))
                .andExpect(jsonPath("$.minimumCycleSeconds").value(60))
                .andExpect(jsonPath("$.enabled").value(true));

        assertThat(jdbcTemplate.queryForList("SELECT name, enabled FROM queue_activity"))
                .containsExactly(Map.of("name", "maimai", "enabled", true));
    }

    @Test
    void createRejectsMissingFieldsInvalidValuesAndDuplicateNames() throws Exception {
        Cookie admin = adminAccessCookie();
        createActivity(admin, "maimai", 2, 60);

        mockMvc.perform(post(ADMIN_ACTIVITIES)
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"chunithm\",\"capacity\":1}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post(ADMIN_ACTIVITIES)
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson("chunithm", 0, 60)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Capacity must be between 1 and 100"));
        mockMvc.perform(post(ADMIN_ACTIVITIES)
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson("MAIMAI", 1, 60)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("An activity named 'MAIMAI' already exists"));

        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM queue_activity", Integer.class))
                .isEqualTo(1);
    }

    @Test
    void playersSeeOnlyActivitiesThatAreOnWithIdNameAndCapacity() throws Exception {
        Cookie admin = adminAccessCookie();
        createActivity(admin, "Wacca", 1, 30);
        long chunithm = createActivity(admin, "chunithm", 1, 30);
        createActivity(admin, "maimai", 2, 60);
        updateActivity(admin, chunithm, "chunithm", 1, 30, false);

        mockMvc.perform(get("/api/activities").cookie(playerAccessCookie()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", contains("maimai", "Wacca")))
                .andExpect(jsonPath("$[0].capacity").value(2))
                .andExpect(jsonPath("$[0].minimumCycleSeconds").doesNotExist())
                .andExpect(jsonPath("$[0].enabled").doesNotExist());
    }

    @Test
    void adminSeesEveryActivityOnOrOff() throws Exception {
        Cookie admin = adminAccessCookie();
        long chunithm = createActivity(admin, "chunithm", 1, 30);
        createActivity(admin, "maimai", 2, 60);
        updateActivity(admin, chunithm, "chunithm", 1, 30, false);

        mockMvc.perform(get(ADMIN_ACTIVITIES).cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", contains("chunithm", "maimai")))
                .andExpect(jsonPath("$[0].enabled").value(false));
        mockMvc.perform(get(ADMIN_ACTIVITIES + "/" + chunithm).cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("chunithm"))
                .andExpect(jsonPath("$.minimumCycleSeconds").value(30));
    }

    @Test
    void adminSwitchesAnActivityOnAndOffAsOftenAsNeeded() throws Exception {
        Cookie admin = adminAccessCookie();
        Cookie player = playerAccessCookie();
        long maimai = createActivity(admin, "maimai", 2, 60);

        for (int round = 0; round < 2; round++) {
            updateActivity(admin, maimai, "maimai", 2, 60, false);
            mockMvc.perform(get("/api/activities").cookie(player)).andExpect(jsonPath("$", hasSize(0)));

            updateActivity(admin, maimai, "maimai", 2, 60, true);
            mockMvc.perform(get("/api/activities").cookie(player)).andExpect(jsonPath("$", hasSize(1)));
        }
    }

    @Test
    void updateReplacesTheSettingsAndKeepsTheCreationTime() throws Exception {
        Cookie admin = adminAccessCookie();
        long maimai = createActivity(admin, "maimai", 2, 60);
        Timestamp createdBefore =
                jdbcTemplate.queryForObject("SELECT created FROM queue_activity WHERE id = ?", Timestamp.class, maimai);

        mockMvc.perform(put(ADMIN_ACTIVITIES + "/" + maimai)
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson("MaiMai DX", 4, 90, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("MaiMai DX"))
                .andExpect(jsonPath("$.capacity").value(4))
                .andExpect(jsonPath("$.minimumCycleSeconds").value(90));

        Map<String, Object> row =
                jdbcTemplate.queryForMap("SELECT created, updated FROM queue_activity WHERE id = ?", maimai);
        assertThat(row.get("created")).isEqualTo(createdBefore);
        assertThat((Timestamp) row.get("updated")).isAfter(createdBefore);
    }

    @Test
    void updateAllowsRecapitalisingItsOwnNameButNotTakingAnotherOne() throws Exception {
        Cookie admin = adminAccessCookie();
        long maimai = createActivity(admin, "maimai", 2, 60);
        createActivity(admin, "chunithm", 1, 30);

        mockMvc.perform(put(ADMIN_ACTIVITIES + "/" + maimai)
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson("MAIMAI", 2, 60, true)))
                .andExpect(status().isOk());
        mockMvc.perform(put(ADMIN_ACTIVITIES + "/" + maimai)
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson("Chunithm", 2, 60, true)))
                .andExpect(status().isConflict());
    }

    @Test
    void unknownActivityIsNotFound() throws Exception {
        Cookie admin = adminAccessCookie();

        mockMvc.perform(get(ADMIN_ACTIVITIES + "/999").cookie(admin))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Activity with id 999 not found"));
        mockMvc.perform(put(ADMIN_ACTIVITIES + "/999")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson("maimai", 2, 60, true)))
                .andExpect(status().isNotFound());
    }

    @Test
    void activitiesCannotBeDeleted() throws Exception {
        Cookie admin = adminAccessCookie();
        long maimai = createActivity(admin, "maimai", 2, 60);

        mockMvc.perform(delete(ADMIN_ACTIVITIES + "/" + maimai).cookie(admin)).andExpect(status().isMethodNotAllowed());
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM queue_activity", Integer.class))
                .isEqualTo(1);
    }

    @Test
    void playersGetForbiddenOnAdminEndpointsAndAnonymousUsersGetUnauthorized() throws Exception {
        Cookie player = playerAccessCookie();

        mockMvc.perform(get(ADMIN_ACTIVITIES).cookie(player))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        mockMvc.perform(post(ADMIN_ACTIVITIES)
                        .cookie(player)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson("maimai", 2, 60)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/activities")).andExpect(status().isUnauthorized());
        mockMvc.perform(get(ADMIN_ACTIVITIES)).andExpect(status().isUnauthorized());

        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM queue_activity", Integer.class))
                .isZero();
    }

    private long createActivity(Cookie admin, String name, int capacity, int minimumCycleSeconds) throws Exception {
        String body = mockMvc.perform(post(ADMIN_ACTIVITIES)
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson(name, capacity, minimumCycleSeconds)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private void updateActivity(
            Cookie admin, long id, String name, int capacity, int minimumCycleSeconds, boolean enabled)
            throws Exception {
        mockMvc.perform(put(ADMIN_ACTIVITIES + "/" + id)
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson(name, capacity, minimumCycleSeconds, enabled)))
                .andExpect(status().isOk());
    }

    private static String createJson(String name, int capacity, int minimumCycleSeconds) {
        return String.format(
                "{\"name\":\"%s\",\"capacity\":%d,\"minimumCycleSeconds\":%d}", name, capacity, minimumCycleSeconds);
    }

    private static String updateJson(String name, int capacity, int minimumCycleSeconds, boolean enabled) {
        return String.format(
                "{\"name\":\"%s\",\"capacity\":%d,\"minimumCycleSeconds\":%d,\"enabled\":%b}",
                name, capacity, minimumCycleSeconds, enabled);
    }
}

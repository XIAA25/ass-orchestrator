package com.ass.integrationtests;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

// Only who may ask: the tests' machine has no pg_dump of the right version. The backup itself, and restoring it, is
// tested on the whole stack (e2e/backup_e2e.py in the stack repository).
class BackupIntegrationTest extends AbstractIntegrationTest {

    @Test
    void onlyAdminsDownloadABackup() throws Exception {
        mockMvc.perform(get("/api/admin/backup")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/backup").cookie(playerAccessCookie())).andExpect(status().isForbidden());
    }
}

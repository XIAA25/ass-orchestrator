package com.ass.integrationtests;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

class BrandingIntegrationTest extends AbstractIntegrationTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0, 0, 13, 'I', 'H'};
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 16, 'J', 'F'};

    private Cookie admin;

    @BeforeEach
    void logInAsAdmin() throws Exception {
        admin = adminAccessCookie();
    }

    @Test
    void anyoneCanReadTheBrandingAndAFreshInstallationHasTheDefaults() throws Exception {
        mockMvc.perform(get("/api/branding"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Arcade Scheduling System"))
                .andExpect(jsonPath("$.primaryColor").value("#2563eb"))
                .andExpect(jsonPath("$.secondaryColor").value("#5b4bff"))
                .andExpect(jsonPath("$.currencyName").value("coins"))
                .andExpect(jsonPath("$.logoUrl").doesNotExist());
    }

    @Test
    void theAdminChangesTheNameAndColoursForEveryone() throws Exception {
        update("  XIAA-play ", "#F97316", "#0EA5E9")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("XIAA-play"))
                .andExpect(jsonPath("$.primaryColor").value("#f97316"))
                .andExpect(jsonPath("$.secondaryColor").value("#0ea5e9"));

        mockMvc.perform(get("/api/branding"))
                .andExpect(jsonPath("$.name").value("XIAA-play"))
                .andExpect(jsonPath("$.primaryColor").value("#f97316"))
                .andExpect(jsonPath("$.secondaryColor").value("#0ea5e9"))
                .andExpect(jsonPath("$.currencyName").value("burgers"));
    }

    @Test
    void invalidNamesAndColoursAreRefused() throws Exception {
        update("", "#f97316", "#5b4bff")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Name must be 1 to 40 characters long"));
        update("XIAA-play", "orange", "#5b4bff")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Colours must be written as #rrggbb, for example #f97316"));
        update("XIAA-play", "#f97316", "purple")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Colours must be written as #rrggbb, for example #f97316"));
        mockMvc.perform(put("/api/admin/branding")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"XIAA-play\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/branding")).andExpect(jsonPath("$.name").value("Arcade Scheduling System"));
    }

    @Test
    void theAdminSetsWherePlayersOpenTheDashboard() throws Exception {
        mockMvc.perform(get("/api/branding"))
                .andExpect(jsonPath("$.playerAddress").doesNotExist());
        setPlayerAddress("192.168.1.20", admin)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.playerAddress").value("http://192.168.1.20"));
        setPlayerAddress("localhost", admin).andExpect(status().isBadRequest());

        // Saving the rest of the branding keeps it.
        update("XIAA-play", "#f97316", "#0ea5e9").andExpect(status().isOk());
        mockMvc.perform(get("/api/branding"))
                .andExpect(jsonPath("$.playerAddress").value("http://192.168.1.20"));

        setPlayerAddress("", admin)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.playerAddress").doesNotExist());
        setPlayerAddress("192.168.1.20", playerAccessCookie()).andExpect(status().isForbidden());
    }

    @Test
    void aLogoIsServedFromItsOwnUrlWithLongLivedCaching() throws Exception {
        String logoUrl = logoUrlOf(uploadLogo(PNG, admin)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.logoUrl").isString()));

        mockMvc.perform(get(logoUrl))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andExpect(content().bytes(PNG))
                .andExpect(header().string("Cache-Control", "max-age=31536000, public, immutable"))
                .andExpect(header().exists("ETag"));
        mockMvc.perform(get("/api/branding")).andExpect(jsonPath("$.logoUrl").value(logoUrl));
    }

    @Test
    void replacingTheLogoGivesANewUrlAndDeletesTheOldImage() throws Exception {
        String firstUrl = logoUrlOf(uploadLogo(PNG, admin));
        String secondUrl = logoUrlOf(uploadLogo(JPEG, admin));

        assertThat(secondUrl).isNotEqualTo(firstUrl);
        mockMvc.perform(get(firstUrl)).andExpect(status().isNotFound());
        mockMvc.perform(get(secondUrl)).andExpect(content().contentType("image/jpeg"));
        assertThat(imageCount()).isEqualTo(1);
    }

    @Test
    void removingTheLogoDeletesItsImage() throws Exception {
        String logoUrl = logoUrlOf(uploadLogo(PNG, admin));

        mockMvc.perform(delete("/api/admin/branding/logo").cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.logoUrl").doesNotExist());
        mockMvc.perform(get(logoUrl)).andExpect(status().isNotFound());
        assertThat(imageCount()).isZero();
        // Removing again changes nothing.
        mockMvc.perform(delete("/api/admin/branding/logo").cookie(admin)).andExpect(status().isOk());
    }

    @Test
    void onlyPngJpegAndWebpUpTo5MbAreAccepted() throws Exception {
        byte[] svg = "<svg xmlns=\"http://www.w3.org/2000/svg\"><script>alert(1)</script></svg>"
                .getBytes(StandardCharsets.UTF_8);
        uploadLogo(svg, admin)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Only PNG, JPEG and WebP images are accepted"));
        byte[] tooLarge = new byte[5 * 1024 * 1024 + 1];
        System.arraycopy(PNG, 0, tooLarge, 0, PNG.length);
        uploadLogo(tooLarge, admin)
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.detail").value("The image must be at most 5 MB"));
        assertThat(imageCount()).isZero();
    }

    @Test
    void onlyAdminsChangeTheBranding() throws Exception {
        Cookie player = playerAccessCookie();
        mockMvc.perform(put("/api/admin/branding")
                        .cookie(player)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(brandingJson("Mine", "#000000", "#ffffff")))
                .andExpect(status().isForbidden());
        uploadLogo(PNG, player).andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/admin/branding/logo").cookie(player)).andExpect(status().isForbidden());
        mockMvc.perform(put("/api/admin/branding")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(brandingJson("Mine", "#000000", "#ffffff")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void anUnknownImageIsNotFound() throws Exception {
        mockMvc.perform(get("/api/images/999999")).andExpect(status().isNotFound());
    }

    private ResultActions update(String name, String primaryColor, String secondaryColor) throws Exception {
        return mockMvc.perform(put("/api/admin/branding")
                .cookie(admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content(brandingJson(name, primaryColor, secondaryColor)));
    }

    private ResultActions setPlayerAddress(String playerAddress, Cookie cookie) throws Exception {
        return mockMvc.perform(put("/api/admin/branding/player-address")
                .cookie(cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"playerAddress\":\"" + playerAddress + "\"}"));
    }

    private ResultActions uploadLogo(byte[] bytes, Cookie cookie) throws Exception {
        return mockMvc.perform(multipart(HttpMethod.PUT, "/api/admin/branding/logo")
                .file(new MockMultipartFile("file", "logo", "application/octet-stream", bytes))
                .cookie(cookie));
    }

    private static String logoUrlOf(ResultActions response) throws Exception {
        return JsonPath.read(response.andReturn().getResponse().getContentAsString(), "$.logoUrl");
    }

    private int imageCount() {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM image", Integer.class);
    }

    private static String brandingJson(String name, String primaryColor, String secondaryColor) {
        return String.format(
                "{\"name\":\"%s\",\"primaryColor\":\"%s\",\"secondaryColor\":\"%s\",\"currencyName\":\"burgers\"}",
                name, primaryColor, secondaryColor);
    }
}

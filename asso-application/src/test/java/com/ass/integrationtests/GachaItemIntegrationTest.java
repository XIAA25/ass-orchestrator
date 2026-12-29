package com.ass.integrationtests;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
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
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

/** The rarities and the items, managed by the admin (gacha spec, G-D1 and G-D3). */
class GachaItemIntegrationTest extends AbstractIntegrationTest {

    private static final String RARITIES = "/api/admin/gacha/rarities";
    private static final String ITEMS = "/api/admin/gacha/items";
    private static final byte[] PNG = png(1000, 500);
    private static final byte[] OTHER_PNG = png(300, 300);

    private Cookie admin;
    private String defaults;
    private long common;
    private long rare;

    @BeforeEach
    void readTheDefaults() throws Exception {
        admin = adminAccessCookie();
        defaults = body(mockMvc.perform(get(RARITIES).cookie(admin)).andExpect(status().isOk()));
        common = ((Number) JsonPath.read(defaults, "$[0].id")).longValue();
        rare = ((Number) JsonPath.read(defaults, "$[2].id")).longValue();
    }

    // The migration's rarities stay for the other tests: one that a test removed gets its old id back.
    @AfterEach
    void restoreTheRarities() {
        jdbcTemplate.update("DELETE FROM gacha_item");
        jdbcTemplate.update("DELETE FROM gacha_rarity");
        List<Map<String, Object>> rows = JsonPath.read(defaults, "$");
        for (int position = 0; position < rows.size(); position++) {
            Map<String, Object> row = rows.get(position);
            jdbcTemplate.update(
                    "INSERT INTO gacha_rarity (id, position, name, color, effect, pull_chance, max_creation_chance,"
                            + " duplicate_coins) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                    row.get("id"),
                    position,
                    row.get("name"),
                    row.get("color"),
                    row.get("effect"),
                    row.get("pullChance"),
                    row.get("maxCreationChance"),
                    row.get("duplicateCoins"));
        }
    }

    @Test
    void itStartsWithElevenRaritiesWithoutItems() throws Exception {
        List<Integer> pullChances = JsonPath.read(defaults, "$[*].pullChance");
        assertThat(pullChances).hasSize(11);
        assertThat(pullChances.stream().mapToInt(Integer::intValue).sum()).isEqualTo(10_000);
        mockMvc.perform(get(RARITIES).cookie(admin))
                .andExpect(jsonPath("$[0].name").value("Common"))
                .andExpect(jsonPath("$[0].items").value(0))
                .andExpect(jsonPath("$[10].name").value("Transcendental"))
                .andExpect(jsonPath("$[10].effect").value("RAINBOW"))
                .andExpect(jsonPath("$[10].pullChance").value(10));
    }

    @Test
    void raritiesAreRenamedReorderedAddedAndRemovedAtOnce() throws Exception {
        createItem("Kirby", rare);

        updateRarities(rarity(rare, " Fancy ", 4000), rarity(null, "Brand new", 5000), rarity(common, "Plain", 1000))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", contains("Fancy", "Brand new", "Plain")))
                .andExpect(jsonPath("$[0].id").value(rare))
                .andExpect(jsonPath("$[0].items").value(1))
                .andExpect(jsonPath("$[1].color").value("#abcdef"))
                .andExpect(jsonPath("$[1].effect").value("GLOW"))
                .andExpect(jsonPath("$[1].maxCreationChance").value(2000))
                .andExpect(jsonPath("$[1].duplicateCoins").value(50));

        assertThat(count("gacha_rarity")).isEqualTo(3);
    }

    @Test
    void aRarityWithItemsCannotBeRemovedUntilTheyAreMovedOrDeleted() throws Exception {
        long kirby = createItem("Kirby", rare);
        long yoshi = createItem("Yoshi", rare);
        updateRarities(rarity(common, "Common", 10_000))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Rare still has 2 items. Move or delete them first"));
        assertThat(count("gacha_rarity")).isEqualTo(11);

        updateItem(kirby, "Kirby", "Pink", common, null).andExpect(status().isOk());
        mockMvc.perform(delete(ITEMS + "/" + yoshi).cookie(admin)).andExpect(status().isNoContent());

        updateRarities(rarity(common, "Common", 10_000))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].items").value(1));
    }

    @Test
    void wrongRaritiesAreRefusedAndNothingChanges() throws Exception {
        refused("The pull chances must add up to 100%", rarity(common, "Common", 9999));
        refused("rare is there twice", rarity(common, "Rare", 5000), rarity(rare, "rare", 5000));
        refused("Common is there twice", rarity(common, "Uncommon", 5000), rarity(common, "Common", 5000));
        refused("A rarity's name must be 1 to 30 characters long", rarity(common, "  ", 10_000));
        refused("The pull chance must be between 0% and 100% (Common)", rarity(common, "Common", -1));
        refused("There must be 1 to 20 rarities");
        refused(
                "Colours must be written as #rrggbb, for example #f97316",
                rarity(common, "Common", 10_000).replace("#ABCDEF", "red"));
        updateRarities(rarity(common, "Common", 10_000).replace("GLOW", "FIRE")).andExpect(status().isBadRequest());
        updateRarities("{\"name\":\"Common\"}").andExpect(status().isBadRequest());
        updateRarities(rarity(999_999L, "Ghost", 10_000)).andExpect(status().isNotFound());

        assertThat(body(mockMvc.perform(get(RARITIES).cookie(admin)))).isEqualTo(defaults);
    }

    @Test
    void withoutAPictureSearchNothingIsSuggested() throws Exception {
        mockMvc.perform(get("/api/gacha/picture-suggestions")
                        .param("name", "Kirby")
                        .cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void anItemIsAddedListedChangedAndDeleted() throws Exception {
        long kirby = createItem("  Kirby ", rare);
        createItem("ace", rare);
        items(rare)
                .andExpect(jsonPath("$[*].name", contains("ace", "Kirby")))
                .andExpect(jsonPath("$[1].description").value("Something"));
        items(common).andExpect(jsonPath("$").isEmpty());

        updateItem(kirby, "KIRBY", "Eats everything", common, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("KIRBY"))
                .andExpect(jsonPath("$.rarityId").value(common));

        mockMvc.perform(delete(ITEMS + "/" + kirby).cookie(admin)).andExpect(status().isNoContent());
        items(common).andExpect(jsonPath("$").isEmpty());
        assertThat(count("image")).isEqualTo(1);
        mockMvc.perform(delete(ITEMS + "/" + kirby).cookie(admin)).andExpect(status().isNotFound());
        updateItem(kirby, "Kirby", "Back", common, null).andExpect(status().isNotFound());
        items(999_999).andExpect(status().isNotFound());
    }

    @Test
    void aNameExistsOnceInAnyRarityAndCapitals() throws Exception {
        createItem("Kirby", rare);
        long yoshi = createItem("Yoshi", rare);

        create(" kIRBY ", "Another", common, PNG)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("An item named 'kIRBY' already exists"));
        updateItem(yoshi, "KIRBY", "Not anymore", rare, null).andExpect(status().isConflict());
        assertThat(count("gacha_item")).isEqualTo(2);
        assertThat(count("image")).isEqualTo(2);
    }

    @Test
    void theSameNameAtTheSameMomentIsStoredOnce() throws Exception {
        List<Callable<Integer>> creations = new ArrayList<>();
        for (int index = 0; index < 8; index++) {
            creations.add(() ->
                    create("Kirby", "Pink", rare, PNG).andReturn().getResponse().getStatus());
        }
        List<Integer> statuses = new ArrayList<>();
        try (ExecutorService executorService = Executors.newFixedThreadPool(creations.size())) {
            for (Future<Integer> creation : executorService.invokeAll(creations)) {
                statuses.add(creation.get());
            }
        }

        assertThat(statuses).containsExactlyInAnyOrder(201, 409, 409, 409, 409, 409, 409, 409);
        assertThat(count("gacha_item")).isEqualTo(1);
        assertThat(count("image")).isEqualTo(1);
    }

    @Test
    void wrongItemsAreRefused() throws Exception {
        create(" ", "Pink", rare, PNG)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("The name must be 1 to 60 characters long"));
        create("Kirby", " ", rare, PNG)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("The description must be 1 to 500 characters long"));
        create("Kirby", "Pink", rare, "not an image".getBytes())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString("Only PNG, JPEG and WebP")));
        create("Kirby", "Pink", 999_999, PNG).andExpect(status().isNotFound());
        mockMvc.perform(multipart(ITEMS)
                        .param("name", "Kirby")
                        .param("description", "Pink")
                        .param("rarityId", String.valueOf(rare))
                        .cookie(admin))
                .andExpect(status().isBadRequest());
        assertThat(count("gacha_item")).isZero();
        assertThat(count("image")).isZero();
    }

    @Test
    void anImageIsReplacedAndOnlyServedToTheAdmin() throws Exception {
        long kirby = createItem("Kirby", rare);
        String oldUrl = JsonPath.read(body(items(rare)), "$[0].imageUrl");
        mockMvc.perform(get(oldUrl).cookie(admin))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("private")))
                .andExpect(content().contentType("image/png"));
        assertThat(widthOf(oldUrl)).isEqualTo(800);

        String newUrl = JsonPath.read(body(updateItem(kirby, "Kirby", "Pink", rare, OTHER_PNG)), "$.imageUrl");
        assertThat(newUrl).isNotEqualTo(oldUrl);
        assertThat(widthOf(newUrl)).isEqualTo(300);
        assertThat(count("image")).isEqualTo(1);

        mockMvc.perform(get(newUrl).cookie(playerAccessCookie())).andExpect(status().isForbidden());
        Long imageId = jdbcTemplate.queryForObject("SELECT id FROM image", Long.class);
        mockMvc.perform(get("/api/images/" + imageId).cookie(admin)).andExpect(status().isNotFound());
    }

    @Test
    void playersCannotManageAnything() throws Exception {
        long kirby = createItem("Kirby", rare);
        Cookie player = playerAccessCookie();
        mockMvc.perform(get(RARITIES).cookie(player)).andExpect(status().isForbidden());
        mockMvc.perform(get(RARITIES + "/" + rare + "/items").cookie(player)).andExpect(status().isForbidden());
        mockMvc.perform(delete(ITEMS + "/" + kirby).cookie(player)).andExpect(status().isForbidden());
        admin = player;
        create("Yoshi", "Green", rare, PNG).andExpect(status().isForbidden());
        updateItem(kirby, "Mine", "Now", rare, null).andExpect(status().isForbidden());
        updateRarities(rarity(common, "Mine", 10_000)).andExpect(status().isForbidden());
    }

    private int widthOf(String imageUrl) throws Exception {
        byte[] data = mockMvc.perform(get(imageUrl).cookie(admin))
                .andReturn()
                .getResponse()
                .getContentAsByteArray();
        return ImageIO.read(new ByteArrayInputStream(data)).getWidth();
    }

    private static byte[] png(int width, int height) {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), "png", output);
            return output.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void refused(String detail, String... rarities) throws Exception {
        updateRarities(rarities)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(detail));
    }

    private static String rarity(Long id, String name, int pullChance) {
        return String.format(
                "{\"id\":%d,\"name\":\"%s\",\"color\":\"#ABCDEF\",\"effect\":\"GLOW\",\"pullChance\":%d,"
                        + "\"maxCreationChance\":2000,\"duplicateCoins\":50}",
                id, name, pullChance);
    }

    private ResultActions updateRarities(String... rarities) throws Exception {
        return mockMvc.perform(put(RARITIES)
                .cookie(admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rarities\":[" + String.join(",", rarities) + "]}"));
    }

    private long createItem(String name, long rarityId) throws Exception {
        String created = body(create(name, "Something", rarityId, PNG).andExpect(status().isCreated()));
        return ((Number) JsonPath.read(created, "$.id")).longValue();
    }

    private ResultActions create(String name, String description, long rarityId, byte[] image) throws Exception {
        return send(multipart(ITEMS), name, description, rarityId, image);
    }

    private ResultActions updateItem(long id, String name, String description, long rarityId, byte[] image)
            throws Exception {
        return send(multipart(HttpMethod.PUT, ITEMS + "/" + id), name, description, rarityId, image);
    }

    private ResultActions send(
            MockMultipartHttpServletRequestBuilder request,
            String name,
            String description,
            long rarityId,
            byte[] image)
            throws Exception {
        if (image != null) {
            request.file(new MockMultipartFile("image", "image", "application/octet-stream", image));
        }
        return mockMvc.perform(request.param("name", name)
                .param("description", description)
                .param("rarityId", String.valueOf(rarityId))
                .cookie(admin));
    }

    private ResultActions items(long rarityId) throws Exception {
        return mockMvc.perform(get(RARITIES + "/" + rarityId + "/items").cookie(admin));
    }

    private static String body(ResultActions response) throws Exception {
        return response.andReturn().getResponse().getContentAsString();
    }

    private int count(String table) {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM " + table, Integer.class);
    }
}

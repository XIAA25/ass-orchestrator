package com.ass.integrationtests;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ass.facades.GachaFacade;
import com.ass.services.CurrencyService;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Pulling, creating items, gifts, the collection and the settings (gacha spec, G-D2 to G-D5 and G-D9). Nothing is left to chance: one rarity gets
 * every pull. An empty one always gives a creation; one with items and no creation chance always gives an item.
 */
class PullIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private CurrencyService currencyService;

    @Autowired
    private GachaFacade gachaFacade;

    private Cookie admin;
    private Cookie player;
    private long playerId;
    private List<Map<String, Object>> defaults;
    private long common;
    private long rare;

    @BeforeEach
    void createPlayer() throws Exception {
        defaults = jdbcTemplate.queryForList("SELECT * FROM gacha_rarity ORDER BY position");
        common = (long) defaults.get(0).get("id");
        rare = (long) defaults.get(2).get("id");
        admin = adminAccessCookie();
        MockHttpServletResponse registration = registerPlayer("alice", "player-password");
        player = registration.getCookie("access_token");
        playerId = registeredPlayerId(registration);
    }

    @AfterEach
    void restoreTheRarities() {
        for (Map<String, Object> row : defaults) {
            jdbcTemplate.update(
                    "UPDATE gacha_rarity SET pull_chance = ?, max_creation_chance = ? WHERE id = ?",
                    row.get("pull_chance"),
                    row.get("max_creation_chance"),
                    row.get("id"));
        }
    }

    @Test
    void aPlayerStartsWithNothing() throws Exception {
        gacha().andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(0))
                .andExpect(jsonPath("$.pullPrice").value(100))
                .andExpect(jsonPath("$.maxWaitingCreations").value(10))
                .andExpect(jsonPath("$.rarities.length()").value(11))
                .andExpect(jsonPath("$.rarities[0].name").value("Common"))
                .andExpect(jsonPath("$.rarities[0].owned").value(0));
        pull(1).andExpect(status().isConflict()).andExpect(jsonPath("$.detail").value("You can't afford a pull now"));
    }

    @Test
    void newItemsAreKeptAndDuplicatesSold() throws Exception {
        onlyPull(common);
        long kirby = item("Kirby", common);
        item("Hidden", rare);
        coins(1000);

        pull(3).andExpect(status().isOk())
                .andExpect(jsonPath("$.pulls[*].kind", contains("NEW_ITEM", "DUPLICATE", "DUPLICATE")))
                .andExpect(jsonPath("$.pulls[0].item.name").value("Kirby"))
                .andExpect(jsonPath("$.pulls[0].coins").value(0))
                .andExpect(jsonPath("$.pulls[1].coins").value(duplicateCoins()))
                .andExpect(jsonPath("$.gacha.balance").value(1000 - 300 + 2 * duplicateCoins()))
                .andExpect(jsonPath("$.gacha.rarities[0].owned").value(1))
                .andExpect(jsonPath("$.gacha.rarities[2].items").value(1))
                .andExpect(jsonPath("$.gacha.rarities[2].owned").value(0));

        assertThat(balance()).isEqualTo(1000 - 300 + 2 * duplicateCoins());
        mockMvc.perform(get("/api/gacha/items").cookie(player))
                .andExpect(jsonPath("$[*].id", contains((int) kirby)))
                .andExpect(jsonPath("$[0].description").value("Something"));
    }

    @Test
    void itIsAllOrNothing() throws Exception {
        onlyPull(common);
        coins(250);

        pull(3).andExpect(status().isConflict()).andExpect(jsonPath("$.detail").value("You can afford 2 pulls now"));
        for (String count : new String[] {"0", "-1", "1001", "null"}) {
            pull(count).andExpect(status().isBadRequest());
        }

        assertThat(balance()).isEqualTo(250);
        assertThat(count("gacha_waiting_creation")).isZero();
    }

    @Test
    void aBigPullCanPassTheLimitOnCreationsAndThenBlocksTheNext() throws Exception {
        onlyPull(rare);
        coins(100_000);

        pull(9).andExpect(status().isOk())
                .andExpect(jsonPath("$.gacha.rarities[2].waitingCreations").value(9));
        pull(12).andExpect(status().isOk())
                .andExpect(jsonPath("$.gacha.rarities[2].waitingCreations").value(21));
        pull(1).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail")
                        .value("You have 21 creations waiting. You can pull again when you have fewer than 10"));

        settings(
                        "{\"pullPrice\": 50, \"maxWaitingCreations\": 22, \"prestigeBonusPercent\": 1, \"maxBonusPrestiges\": 200, \"nsfwPicturesAllowed\": false}")
                .andExpect(status().isOk());
        pull(1).andExpect(status().isOk()).andExpect(jsonPath("$.gacha.balance").value(100_000 - 2100 - 50));
    }

    @Test
    void theSameCoinsAreNeverSpentTwice() throws Exception {
        onlyPull(common);
        item("Kirby", common);
        jdbcTemplate.update("UPDATE gacha_rarity SET duplicate_coins = 0 WHERE id = ?", common);
        coins(500);
        List<Callable<Integer>> requests = new ArrayList<>();
        for (int index = 0; index < 8; index++) {
            requests.add(() -> pull(5).andReturn().getResponse().getStatus());
        }
        List<Integer> statuses = new ArrayList<>();
        try (ExecutorService executorService = Executors.newFixedThreadPool(requests.size())) {
            for (Future<Integer> response : executorService.invokeAll(requests)) {
                statuses.add(response.get());
            }
        }
        jdbcTemplate.update(
                "UPDATE gacha_rarity SET duplicate_coins = ? WHERE id = ?",
                defaults.get(0).get("duplicate_coins"),
                common);

        assertThat(statuses).containsExactlyInAnyOrder(200, 409, 409, 409, 409, 409, 409, 409);
        assertThat(balance()).isZero();
        assertThat(count("gacha_owned_item")).isEqualTo(1);
    }

    @Test
    void aThousandPullsWork() throws Exception {
        for (int index = 0; index < 20; index++) {
            item("Item " + index, common);
        }
        coins(100_000);

        String outcome = body(pull(1000).andExpect(status().isOk()));

        List<String> kinds = JsonPath.read(outcome, "$.pulls[*].kind");
        List<Number> sold = JsonPath.read(outcome, "$.pulls[*].coins");
        assertThat(kinds).hasSize(1000);
        assertThat(kinds.stream().filter("NEW_ITEM"::equals)).hasSize(count("gacha_owned_item"));
        assertThat(kinds.stream().filter("CREATION"::equals)).hasSize(count("gacha_waiting_creation"));
        assertThat(balance())
                .isEqualTo(sold.stream().mapToLong(Number::longValue).sum());
    }

    @Test
    void onlyOwnersSeeAnItemsImage() throws Exception {
        onlyPull(common);
        item("Kirby", common);
        long hidden = item("Hidden", rare);
        coins(100);
        String imageUrl = JsonPath.read(body(pull(1)), "$.pulls[0].item.imageUrl");

        mockMvc.perform(get(imageUrl).cookie(player))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("private")));
        Cookie bob = registerPlayer("bob", "player-password").getCookie("access_token");
        mockMvc.perform(get(imageUrl).cookie(bob)).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/gacha/items/" + hidden + "/image").cookie(player))
                .andExpect(status().isNotFound());
        mockMvc.perform(get(imageUrl)).andExpect(status().isUnauthorized());
    }

    @Test
    void aDeletedItemLeavesEveryCollection() throws Exception {
        onlyPull(common);
        long kirby = item("Kirby", common);
        coins(100);
        pull(1).andExpect(status().isOk());

        mockMvc.perform(delete("/api/admin/gacha/items/" + kirby).cookie(admin)).andExpect(status().isNoContent());

        mockMvc.perform(get("/api/gacha/items").cookie(player))
                .andExpect(jsonPath("$").isEmpty());
        gacha().andExpect(jsonPath("$.rarities[0].owned").value(0));
        assertThat(balance()).isZero();
    }

    @Test
    void withoutTheMetaGameThereIsNoGachaButNothingIsLost() throws Exception {
        onlyPull(common);
        item("Kirby", common);
        coins(200);
        pull(1).andExpect(status().isOk());

        metaGame(false);
        gacha().andExpect(status().isConflict());
        pull(1).andExpect(status().isConflict());
        mockMvc.perform(get("/api/gacha/items").cookie(player)).andExpect(status().isConflict());

        metaGame(true);
        gacha().andExpect(jsonPath("$.balance").value(100))
                .andExpect(jsonPath("$.rarities[0].owned").value(1));
    }

    @Test
    void theAdminChangesTheSettings() throws Exception {
        settings(
                        "{\"pullPrice\": 250, \"maxWaitingCreations\": 5, \"prestigeBonusPercent\": 2, \"maxBonusPrestiges\": 50, \"nsfwPicturesAllowed\": false}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pullPrice").value(250))
                .andExpect(jsonPath("$.prestigeBonusPercent").value(2))
                .andExpect(jsonPath("$.maxBonusPrestiges").value(50))
                .andExpect(jsonPath("$.averageDuplicateReturn").value(averageDuplicateReturn()));
        gacha().andExpect(jsonPath("$.pullPrice").value(250))
                .andExpect(jsonPath("$.maxWaitingCreations").value(5));

        settings(
                        "{\"pullPrice\": 0, \"maxWaitingCreations\": 5, \"prestigeBonusPercent\": 2, \"maxBonusPrestiges\": 50, \"nsfwPicturesAllowed\": false}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("The price of a pull must be between 1 and 1000000"));
        settings(
                        "{\"pullPrice\": 100, \"maxWaitingCreations\": 1001, \"prestigeBonusPercent\": 2, \"maxBonusPrestiges\": 50, \"nsfwPicturesAllowed\": false}")
                .andExpect(status().isBadRequest());
        settings("{\"pullPrice\": 100}").andExpect(status().isBadRequest());
        for (String bonus : new String[] {
            "-1, \"maxBonusPrestiges\": 1, \"nsfwPicturesAllowed\": false",
            "101, \"maxBonusPrestiges\": 1, \"nsfwPicturesAllowed\": false",
            "1, \"maxBonusPrestiges\": -1, \"nsfwPicturesAllowed\": false",
            "1, \"maxBonusPrestiges\": 1001, \"nsfwPicturesAllowed\": false"
        }) {
            settings("{\"pullPrice\": 1, \"maxWaitingCreations\": 5, \"prestigeBonusPercent\": " + bonus + "}")
                    .andExpect(status().isBadRequest());
        }
        admin = player;
        settings(
                        "{\"pullPrice\": 1, \"maxWaitingCreations\": 5, \"prestigeBonusPercent\": 2, \"maxBonusPrestiges\": 50, \"nsfwPicturesAllowed\": false}")
                .andExpect(status().isForbidden());
    }

    @Test
    void prestigesRaiseWhatDuplicatesPayWithDecimals() throws Exception {
        onlyPull(common);
        item("Kirby", common);
        coins(200);
        prestiges(1);

        // 200 - 200, and 5 coins with 1% on top.
        pull(2).andExpect(status().isOk())
                .andExpect(jsonPath("$.pulls[1].coins").value(5.05))
                .andExpect(jsonPath("$.gacha.balance").value(5.05))
                .andExpect(jsonPath("$.gacha.bonusPercent").value(1))
                .andExpect(jsonPath("$.gacha.nextBonusPercent").value(2));
        mockMvc.perform(get("/api/achievements").cookie(player))
                .andExpect(jsonPath("$.balance").value(5.05));

        // 99.05 is not enough for a pull of 100, 100.05 is.
        coins(94);
        pull(1).andExpect(status().isConflict()).andExpect(jsonPath("$.detail").value("You can't afford a pull now"));
        coins(1);
        pull(1).andExpect(status().isOk()).andExpect(jsonPath("$.gacha.balance").value(5.1));
    }

    @Test
    void prestigesPastTheMaximumAddNoBonus() throws Exception {
        settings("{\"pullPrice\": 100, \"maxWaitingCreations\": 10, \"prestigeBonusPercent\": 10,"
                        + " \"maxBonusPrestiges\": 2, \"nsfwPicturesAllowed\": false}")
                .andExpect(status().isOk());
        gacha().andExpect(jsonPath("$.bonusPercent").value(0))
                .andExpect(jsonPath("$.nextBonusPercent").value(10));
        prestiges(2);
        gacha().andExpect(jsonPath("$.bonusPercent").value(20))
                .andExpect(jsonPath("$.nextBonusPercent").value(20));
        prestiges(1);
        gacha().andExpect(jsonPath("$.bonusPercent").value(20))
                .andExpect(jsonPath("$.nextBonusPercent").value(20));
    }

    @Test
    void removingARarityLosesItsWaitingCreations() throws Exception {
        onlyPull(rare);
        coins(200);
        pull(2).andExpect(status().isOk());
        give("creations", creations(rare, 1)).andExpect(status().isNoContent());
        String rarities = body(mockMvc.perform(get("/api/admin/gacha/rarities").cookie(admin))
                .andExpect(jsonPath("$[2].waitingCreations").value(3)));
        List<Map<String, Object>> kept = JsonPath.read(rarities, "$[?(@.id != " + rare + ")]");
        kept.get(0).put("pullChance", 10_000);
        try {
            mockMvc.perform(put("/api/admin/gacha/rarities")
                            .cookie(admin)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"rarities\":" + JsonPath.parse(kept).jsonString() + "}"))
                    .andExpect(status().isOk());

            assertThat(count("gacha_waiting_creation")).isZero();
            // Nor is the player told about a creation they no longer have.
            unseenGifts().andExpect(jsonPath("$[*].kind", contains("COINS")));
            gacha().andExpect(jsonPath("$.rarities.length()").value(10));
        } finally {
            restore(defaults.get(2));
        }
    }

    @Test
    void aCreationBecomesAnItemOfItsAuthor() throws Exception {
        onlyPull(rare);
        coins(200);
        pull(2).andExpect(status().isOk());

        useCreation(player, " Kirby ", rare)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rarities[2].waitingCreations").value(1))
                .andExpect(jsonPath("$.rarities[2].items").value(1))
                .andExpect(jsonPath("$.rarities[2].owned").value(1));

        String items = body(mockMvc.perform(get("/api/gacha/items").cookie(player))
                .andExpect(jsonPath("$[0].name").value("Kirby"))
                .andExpect(jsonPath("$[0].author").value("alice")));
        mockMvc.perform(get((String) JsonPath.read(items, "$[0].imageUrl")).cookie(player))
                .andExpect(status().isOk());

        // The admin can change it, and the author stays.
        mockMvc.perform(multipart(HttpMethod.PUT, "/api/admin/gacha/items/" + JsonPath.read(items, "$[0].id"))
                        .param("name", "Kirby")
                        .param("description", "Better words")
                        .param("rarityId", String.valueOf(rare))
                        .cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.author").value("alice"));
        // One the admin added has none.
        long yoshi = item("Yoshi", rare);
        mockMvc.perform(get("/api/admin/gacha/rarities/" + rare + "/items").cookie(admin))
                .andExpect(jsonPath("$[0].author").value("alice"))
                .andExpect(jsonPath("$[1].id").value(yoshi))
                .andExpect(jsonPath("$[1].author").isEmpty());
    }

    @Test
    void withoutACreationOfThatRarityNothingIsStored() throws Exception {
        onlyPull(rare);
        coins(100);
        pull(1).andExpect(status().isOk());

        useCreation(player, "Kirby", common)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("You have no creation of this rarity waiting"));
        useCreation(player, "Kirby", 999_999).andExpect(status().isNotFound());
        useCreation(player, " ", rare).andExpect(status().isBadRequest());

        assertThat(count("gacha_item")).isZero();
        assertThat(count("image")).isZero();
        assertThat(count("gacha_waiting_creation")).isEqualTo(1);
    }

    @Test
    void aNameInUseIsToldAndRefusedAndKeepsTheCreation() throws Exception {
        item("Kirby", common);
        onlyPull(rare);
        coins(100);
        pull(1).andExpect(status().isOk());

        nameCheck(" kIRBY ")
                .andExpect(status().isOk())
                .andExpect(content().json("{\"taken\":true}", JsonCompareMode.STRICT));
        nameCheck("Yoshi").andExpect(jsonPath("$.taken").value(false));
        useCreation(player, "KIRBY", rare).andExpect(status().isConflict());

        assertThat(count("gacha_waiting_creation")).isEqualTo(1);
        assertThat(count("gacha_item")).isEqualTo(1);
    }

    @Test
    void oneCreationMakesOneItemEvenAtTheSameMoment() throws Exception {
        onlyPull(rare);
        coins(100);
        pull(1).andExpect(status().isOk());
        List<Callable<Integer>> requests = new ArrayList<>();
        for (int index = 0; index < 6; index++) {
            String name = "Item " + index;
            requests.add(() ->
                    useCreation(player, name, rare).andReturn().getResponse().getStatus());
        }
        List<Integer> statuses = new ArrayList<>();
        try (ExecutorService executorService = Executors.newFixedThreadPool(requests.size())) {
            for (Future<Integer> response : executorService.invokeAll(requests)) {
                statuses.add(response.get());
            }
        }

        assertThat(statuses).containsExactlyInAnyOrder(201, 409, 409, 409, 409, 409);
        assertThat(count("gacha_item")).isEqualTo(1);
        assertThat(count("gacha_owned_item")).isEqualTo(1);
        assertThat(count("image")).isEqualTo(1);
    }

    @Test
    void withoutTheMetaGameACreationWaits() throws Exception {
        onlyPull(rare);
        coins(100);
        pull(1).andExpect(status().isOk());

        metaGame(false);
        useCreation(player, "Kirby", rare).andExpect(status().isConflict());
        nameCheck("Kirby").andExpect(status().isConflict());

        metaGame(true);
        useCreation(player, "Kirby", rare).andExpect(status().isCreated());
    }

    @Test
    void freePullsAreUsedBeforeCoins() throws Exception {
        onlyPull(rare);
        coins(500);
        give("free-pulls", "{\"amount\": 3}").andExpect(status().isNoContent());
        gacha().andExpect(jsonPath("$.freePulls").value(3))
                .andExpect(jsonPath("$.balance").value(500));

        pull(9).andExpect(status().isConflict()).andExpect(jsonPath("$.detail").value("You can afford 8 pulls now"));
        pull(2).andExpect(status().isOk())
                .andExpect(jsonPath("$.gacha.freePulls").value(1))
                .andExpect(jsonPath("$.gacha.balance").value(500));
        pull(4).andExpect(status().isOk())
                .andExpect(jsonPath("$.gacha.freePulls").value(0))
                .andExpect(jsonPath("$.gacha.balance").value(200));

        // Nothing was paid for the first two, so there is no transaction for them.
        assertThat(jdbcTemplate.queryForList(
                        "SELECT amount FROM currency_transaction WHERE reason = 'PULL'", Integer.class))
                .containsExactly(-300);
    }

    @Test
    void theSameFreePullsAreNeverUsedTwice() throws Exception {
        onlyPull(common);
        item("Kirby", common);
        jdbcTemplate.update("UPDATE gacha_rarity SET duplicate_coins = 0 WHERE id = ?", common);
        give("free-pulls", "{\"amount\": 5}").andExpect(status().isNoContent());
        List<Callable<Integer>> requests = new ArrayList<>();
        for (int index = 0; index < 8; index++) {
            requests.add(() -> pull(5).andReturn().getResponse().getStatus());
        }
        List<Integer> statuses = new ArrayList<>();
        try (ExecutorService executorService = Executors.newFixedThreadPool(requests.size())) {
            for (Future<Integer> response : executorService.invokeAll(requests)) {
                statuses.add(response.get());
            }
        } finally {
            jdbcTemplate.update(
                    "UPDATE gacha_rarity SET duplicate_coins = ? WHERE id = ?",
                    defaults.get(0).get("duplicate_coins"),
                    common);
        }

        assertThat(statuses).containsExactlyInAnyOrder(200, 409, 409, 409, 409, 409, 409, 409);
        gacha().andExpect(jsonPath("$.freePulls").value(0));
    }

    @Test
    void givenCreationsMayPassTheLimitAndThenBlockPulling() throws Exception {
        coins(100);
        give("creations", creations(rare, 9)).andExpect(status().isNoContent());
        give("creations", creations(common, 5)).andExpect(status().isNoContent());

        gacha().andExpect(jsonPath("$.rarities[0].waitingCreations").value(5))
                .andExpect(jsonPath("$.rarities[2].waitingCreations").value(9));
        pull(1).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail")
                        .value("You have 14 creations waiting. You can pull again when you have fewer than 10"));
        useCreation(player, "Kirby", rare).andExpect(status().isCreated());
    }

    @Test
    void thePlayerIsToldAboutGiftsUntilTheyHaveSeenThem() throws Exception {
        coins(500);
        give("free-pulls", "{\"amount\": 3}").andExpect(status().isNoContent());
        give("creations", creations(rare, 5)).andExpect(status().isNoContent());

        String gifts = body(unseenGifts()
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].kind", contains("CREATIONS", "FREE_PULLS", "COINS")))
                .andExpect(jsonPath("$[*].amount", contains(5, 3, 500)))
                .andExpect(jsonPath("$[0].rarityName").value("Rare"))
                .andExpect(jsonPath("$[1].rarityName").isEmpty()));
        // Someone else marking theirs changes nothing here.
        Cookie bob = registerPlayer("bob", "player-password").getCookie("access_token");
        int newest = JsonPath.read(gifts, "$[0].id");
        markSeen(bob, newest).andExpect(status().isNoContent());
        unseenGifts().andExpect(jsonPath("$.length()").value(3));

        markSeen(player, JsonPath.read(gifts, "$[1].id")).andExpect(status().isNoContent());
        unseenGifts().andExpect(jsonPath("$[*].kind", contains("CREATIONS")));
        markSeen(player, newest).andExpect(status().isNoContent());
        unseenGifts().andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void giftsAreRefusedOutsideTheirLimitsAndToWhoDoesNotTakePart() throws Exception {
        for (String amount : new String[] {"0", "-1", "null", "1001"}) {
            give("free-pulls", "{\"amount\": " + amount + "}").andExpect(status().isBadRequest());
            give("creations", creations(rare, amount)).andExpect(status().isBadRequest());
        }
        give("creations", creations(rare, 101))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("The amount must be between 1 and 100"));
        give("creations", creations(999_999, 1)).andExpect(status().isNotFound());

        metaGame(false);
        give("free-pulls", "{\"amount\": 1}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("alice is banned or has the meta-game off"));
        give("creations", creations(rare, 1)).andExpect(status().isConflict());
        unseenGifts().andExpect(status().isConflict());
        metaGame(true);

        mockMvc.perform(post("/api/admin/users/" + playerId + "/ban").cookie(admin))
                .andExpect(status().isOk());
        give("free-pulls", "{\"amount\": 1}").andExpect(status().isConflict());
        mockMvc.perform(post("/api/admin/users/" + playerId + "/unban").cookie(admin))
                .andExpect(status().isOk());

        admin = registerPlayer("bob", "player-password").getCookie("access_token");
        give("free-pulls", "{\"amount\": 1}").andExpect(status().isForbidden());
        give("creations", creations(rare, 1)).andExpect(status().isForbidden());
        assertThat(count("gacha_gift")).isZero();
        assertThat(count("gacha_free_pull")).isZero();
        assertThat(count("gacha_waiting_creation")).isZero();
    }

    /** Puts a removed rarity back with its old id, for the other tests. */
    private void restore(Map<String, Object> row) {
        jdbcTemplate.update(
                "INSERT INTO gacha_rarity (id, position, name, color, effect, pull_chance, max_creation_chance,"
                        + " duplicate_coins) VALUES (?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT DO NOTHING",
                row.get("id"),
                row.get("position"),
                row.get("name"),
                row.get("color"),
                row.get("effect"),
                row.get("pull_chance"),
                row.get("max_creation_chance"),
                row.get("duplicate_coins"));
        for (Map<String, Object> rarity : defaults) {
            jdbcTemplate.update(
                    "UPDATE gacha_rarity SET position = ? WHERE id = ?", rarity.get("position"), rarity.get("id"));
        }
    }

    private void onlyPull(long rarityId) {
        jdbcTemplate.update(
                "UPDATE gacha_rarity SET max_creation_chance = 0, pull_chance = CASE WHEN id = ? THEN 10000 ELSE 0 END",
                rarityId);
    }

    private int duplicateCoins() {
        return (int) defaults.get(0).get("duplicate_coins");
    }

    /** Whole, as in every test without a prestige. */
    private long balance() {
        return currencyService.getBalance(playerId).longValueExact();
    }

    private void prestiges(int times) {
        for (int index = 0; index < times; index++) {
            jdbcTemplate.update(
                    "INSERT INTO achievement_prestige (user_id, reward, prestiged_at) VALUES (?, 0, now())", playerId);
        }
    }

    private double averageDuplicateReturn() {
        return defaults.stream()
                        .mapToLong(row -> (long) (int) row.get("pull_chance") * (int) row.get("duplicate_coins"))
                        .sum()
                / 10_000.0;
    }

    private long item(String name, long rarityId) {
        Long imageId = jdbcTemplate.queryForObject(
                "INSERT INTO image (content_type, size_bytes, sha256, data) VALUES ('image/png', 1, repeat('0', 64), '\\x00') RETURNING id",
                Long.class);
        return jdbcTemplate.queryForObject(
                "INSERT INTO gacha_item (name, description, rarity_id, image_id) VALUES (?, 'Something', ?, ?)"
                        + " RETURNING id",
                Long.class,
                name,
                rarityId,
                imageId);
    }

    private ResultActions useCreation(Cookie cookie, String name, long rarityId) throws Exception {
        ByteArrayOutputStream image = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(20, 20, BufferedImage.TYPE_INT_RGB), "png", image);
        return mockMvc.perform(multipart("/api/gacha/items")
                .file(new MockMultipartFile("image", "image", "application/octet-stream", image.toByteArray()))
                .param("name", name)
                .param("description", "Something")
                .param("rarityId", String.valueOf(rarityId))
                .cookie(cookie));
    }

    private ResultActions nameCheck(String name) throws Exception {
        return mockMvc.perform(
                get("/api/gacha/items/name-check").param("name", name).cookie(player));
    }

    private ResultActions give(String what, String body) throws Exception {
        return mockMvc.perform(post("/api/admin/users/" + playerId + "/" + what)
                .cookie(admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private static String creations(long rarityId, Object amount) {
        return "{\"rarityId\": " + rarityId + ", \"amount\": " + amount + "}";
    }

    private ResultActions unseenGifts() throws Exception {
        return mockMvc.perform(get("/api/gacha/gifts/unseen").cookie(player));
    }

    private ResultActions markSeen(Cookie cookie, int lastGiftId) throws Exception {
        return mockMvc.perform(post("/api/gacha/gifts/seen")
                .cookie(cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"lastGiftId\": " + lastGiftId + "}"));
    }

    private void coins(int amount) {
        gachaFacade.giveCoins(playerId, amount);
    }

    private ResultActions gacha() throws Exception {
        return mockMvc.perform(get("/api/gacha").cookie(player));
    }

    private ResultActions pull(Object count) throws Exception {
        return mockMvc.perform(post("/api/gacha/pulls")
                .cookie(player)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"count\":" + count + "}"));
    }

    private ResultActions settings(String body) throws Exception {
        return mockMvc.perform(put("/api/admin/settings/gacha")
                .cookie(admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private void metaGame(boolean on) throws Exception {
        mockMvc.perform(put("/api/users/me/meta-game")
                        .cookie(player)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"metaGameOptIn\":" + on + "}"))
                .andExpect(status().isNoContent());
    }

    private static String body(ResultActions response) throws Exception {
        return response.andReturn().getResponse().getContentAsString();
    }

    private int count(String table) {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM " + table, Integer.class);
    }
}

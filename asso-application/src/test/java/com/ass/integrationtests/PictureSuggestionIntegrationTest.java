package com.ass.integrationtests;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doReturn;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ass.picturesearch.PublicAddressChecker;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.ResultActions;

/** Pictures from the web for a new item, against a fake SearXNG and fake sites. */
class PictureSuggestionIntegrationTest extends AbstractIntegrationTest {

    private static final FakeWeb WEB = new FakeWeb();
    private static final String SUGGESTIONS = "/api/gacha/picture-suggestions";

    @DynamicPropertySource
    static void useFakeWeb(DynamicPropertyRegistry registry) {
        registry.add("ass.picture-search.url", WEB::url);
    }

    @MockitoSpyBean
    private PublicAddressChecker publicAddressChecker;

    private Cookie admin;

    @BeforeEach
    void theFakeSitesCountAsTheInternet() throws Exception {
        WEB.reset();
        admin = adminAccessCookie();
        doReturn(true).when(publicAddressChecker).isPublic(argThat(PictureSuggestionIntegrationTest::isFakeSite));
    }

    @Test
    void picturesAreSuggestedInTheOrderOfTheSearchAndShrunk() throws Exception {
        WEB.searchFinds(WEB.site("/wide.png", 200, png(3200, 800)), WEB.site("/small.png", 200, png(20, 10)));

        List<String> imageUrls = suggest("  Mr. Potato & sons ");

        assertThat(WEB.requests())
                .containsExactly("/search?categories=images&format=json&safesearch=2&q=Mr.%20Potato%20%26%20sons");
        assertThat(imageUrls).hasSize(2).noneMatch(imageUrl -> imageUrl.contains("png"));
        BufferedImage wide = ImageIO.read(new ByteArrayInputStream(fetch(imageUrls.get(0))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsByteArray()));
        assertThat(wide.getWidth()).isEqualTo(1600);
        assertThat(wide.getHeight()).isEqualTo(400);
        fetch(imageUrls.get(1)).andExpect(status().isOk()).andExpect(content().contentType("image/png"));
    }

    @Test
    void theSamePictureIsSuggestedOnceAndThereAreAtMostSixty() throws Exception {
        WEB.searchFinds("https://a.example/1.png", "https://a.example/1.png");
        assertThat(suggest("Brick")).hasSize(1);

        WEB.searchFinds(IntStream.range(0, 90)
                .mapToObj(number -> "https://a.example/" + number + ".png")
                .toArray(String[]::new));
        assertThat(suggest("Brick")).hasSize(60).doesNotHaveDuplicates();
    }

    @Test
    void theAdminDecidesWhetherExplicitPicturesMayBeSuggested() throws Exception {
        nsfwPicturesAllowed(true).andExpect(jsonPath("$.nsfwPicturesAllowed").value(true));
        suggest("Brick");
        nsfwPicturesAllowed(false).andExpect(jsonPath("$.nsfwPicturesAllowed").value(false));
        suggest("Brick");

        assertThat(WEB.requests())
                .containsExactly(
                        "/search?categories=images&format=json&safesearch=0&q=Brick",
                        "/search?categories=images&format=json&safesearch=2&q=Brick");
    }

    @Test
    void aSearchThatFailsSuggestsNothing() throws Exception {
        WEB.searchAnswers(500, "");
        assertThat(suggest("Brick")).isEmpty();
        WEB.searchAnswers(200, "<html>");
        assertThat(suggest("Brick")).isEmpty();
        WEB.searchAnswers(200, "{}");
        assertThat(suggest("Brick")).isEmpty();
    }

    @Test
    void aNameNoItemCanHaveIsNotSearched() throws Exception {
        assertThat(suggest("  ")).isEmpty();
        assertThat(suggest("a".repeat(61))).isEmpty();
        assertThat(WEB.requests()).isEmpty();
    }

    @Test
    void aPictureThatCannotBeUsedIsNotFound() throws Exception {
        WEB.searchFinds(
                WEB.site("/refused", 403, png(20, 10)),
                WEB.site("/page", 200, "<html>".getBytes(StandardCharsets.UTF_8)),
                WEB.site("/huge", 200, new byte[10 * 1024 * 1024 + 1]),
                WEB.redirect("/loop", "/loop"),
                "not an address",
                "data:image/png;base64,AAAA");

        for (String imageUrl : suggest("Brick")) {
            fetch(imageUrl).andExpect(status().isNotFound());
        }
        fetch(SUGGESTIONS + "/made-up/image").andExpect(status().isNotFound());
    }

    @Test
    void aRedirectIsFollowed() throws Exception {
        WEB.site("/there.png", 200, png(20, 10));
        WEB.searchFinds(WEB.redirect("/here.png", "/there.png"));

        fetch(suggest("Brick").getFirst()).andExpect(status().isOk());
    }

    @Test
    void theArcadesOwnNetworkIsNeverAsked() throws Exception {
        // 127.0.0.1 is the same fake site as localhost, but does not count as the internet here.
        String inside = WEB.site("/inside.png", 200, png(20, 10)).replace("localhost", "127.0.0.1");
        WEB.searchFinds(inside, WEB.redirect("/trick.png", inside));

        for (String imageUrl : suggest("Brick")) {
            fetch(imageUrl).andExpect(status().isNotFound());
        }

        assertThat(WEB.requests()).contains("/trick.png").doesNotContain("/inside.png");
    }

    @Test
    void onlyForWhoIsLoggedIn() throws Exception {
        mockMvc.perform(get(SUGGESTIONS).param("name", "Brick")).andExpect(status().isUnauthorized());
        mockMvc.perform(get(SUGGESTIONS + "/x/image")).andExpect(status().isUnauthorized());
    }

    private static boolean isFakeSite(URI uri) {
        return uri != null && "localhost".equals(uri.getHost());
    }

    private List<String> suggest(String name) throws Exception {
        return JsonPath.read(
                mockMvc.perform(get(SUGGESTIONS).param("name", name).cookie(admin))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString(),
                "$[*].imageUrl");
    }

    private ResultActions nsfwPicturesAllowed(boolean allowed) throws Exception {
        return mockMvc.perform(put("/api/admin/settings/gacha")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pullPrice\": 100, \"maxWaitingCreations\": 10, \"prestigeBonusPercent\": 1,"
                                + " \"maxBonusPrestiges\": 200, \"nsfwPicturesAllowed\": " + allowed + "}"))
                .andExpect(status().isOk());
    }

    private ResultActions fetch(String imageUrl) throws Exception {
        return mockMvc.perform(get(imageUrl).cookie(admin));
    }

    private static byte[] png(int width, int height) throws IOException {
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), "png", png);
        return png.toByteArray();
    }
}

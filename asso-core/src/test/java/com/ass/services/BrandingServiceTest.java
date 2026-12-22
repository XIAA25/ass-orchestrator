package com.ass.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ass.domain.settings.Branding;
import com.ass.domain.settings.BrandingBuilder;
import com.ass.exceptions.InvalidBrandingException;
import com.ass.genericrepositories.BrandingCoreRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BrandingServiceTest {

    private static final Branding WITH_LOGO = BrandingBuilder.builder()
            .name("Arcade Scheduling System")
            .primaryColor("#2563eb")
            .secondaryColor("#5b4bff")
            .currencyName("coins")
            .logoImageId(5L)
            .build();

    @Mock
    private BrandingCoreRepository brandingCoreRepository;

    @Mock
    private ImageService imageService;

    @InjectMocks
    private BrandingService brandingService;

    @Test
    void updateTrimsTheNameLowercasesBothColoursAndKeepsTheLogo() {
        when(brandingCoreRepository.findForUpdate()).thenReturn(WITH_LOGO);
        when(brandingCoreRepository.save(any(Branding.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Branding updated = brandingService.update("  XIAA-play ", "#F97316", "#0EA5E9", " burgers ");

        assertThat(updated)
                .isEqualTo(BrandingBuilder.builder()
                        .name("XIAA-play")
                        .primaryColor("#f97316")
                        .secondaryColor("#0ea5e9")
                        .currencyName("burgers")
                        .logoImageId(5L)
                        .build());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "an arcade name that is longer than forty c"})
    void updateRefusesANameThatIsEmptyOrTooLong(String name) {
        assertThatThrownBy(() -> brandingService.update(name, "#f97316", "#5b4bff", "coins"))
                .isInstanceOf(InvalidBrandingException.class)
                .hasMessage("Name must be 1 to 40 characters long");
        verify(brandingCoreRepository, never()).save(any());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"orange", "#f9731", "#f973166", "f97316", "#g97316", "rgb(1,2,3)"})
    void updateRefusesAColourThatIsNotRrggbb(String color) {
        assertThatThrownBy(() -> brandingService.update("XIAA-play", color, "#5b4bff", "coins"))
                .isInstanceOf(InvalidBrandingException.class)
                .hasMessage("Colours must be written as #rrggbb, for example #f97316");
        assertThatThrownBy(() -> brandingService.update("XIAA-play", "#f97316", color, "coins"))
                .isInstanceOf(InvalidBrandingException.class)
                .hasMessage("Colours must be written as #rrggbb, for example #f97316");
        verify(brandingCoreRepository, never()).save(any());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "a currency longer than thirty c"})
    void updateRefusesACurrencyNameThatIsEmptyOrTooLong(String currencyName) {
        assertThatThrownBy(() -> brandingService.update("XIAA-play", "#f97316", "#5b4bff", currencyName))
                .isInstanceOf(InvalidBrandingException.class)
                .hasMessage("The currency's name must be 1 to 30 characters long");
        verify(brandingCoreRepository, never()).save(any());
    }

    @Test
    void setLogoStoresTheNewImageThenDeletesTheOneItReplaces() {
        byte[] png = ImageServiceTest.PNG;
        when(brandingCoreRepository.findForUpdate()).thenReturn(WITH_LOGO);
        when(imageService.create(png, BrandingService.LOGO_MAX_BYTES)).thenReturn(6L);
        when(brandingCoreRepository.save(any(Branding.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(brandingService.setLogo(png).logoImageId()).isEqualTo(6L);

        InOrder order = inOrder(brandingCoreRepository, imageService);
        order.verify(brandingCoreRepository).findForUpdate();
        order.verify(imageService).create(png, BrandingService.LOGO_MAX_BYTES);
        order.verify(brandingCoreRepository).save(any(Branding.class));
        order.verify(imageService).delete(5L);
    }

    @Test
    void removeLogoDeletesTheImageAndDoesNothingWithoutALogo() {
        when(brandingCoreRepository.findForUpdate()).thenReturn(WITH_LOGO);
        when(brandingCoreRepository.save(any(Branding.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(brandingService.removeLogo().logoImageId()).isNull();
        verify(imageService).delete(5L);

        Branding withoutLogo =
                BrandingBuilder.builder(WITH_LOGO).logoImageId(null).build();
        when(brandingCoreRepository.findForUpdate()).thenReturn(withoutLogo);
        assertThat(brandingService.removeLogo()).isEqualTo(withoutLogo);
    }
}

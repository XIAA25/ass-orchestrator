package com.ass.integrationtests;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ass.domain.queue.Activity;
import com.ass.domain.queue.ActivityBuilder;
import com.ass.exceptions.ActivityNameAlreadyTakenException;
import com.ass.genericrepositories.ActivityCoreRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class ActivityRepositoryIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private ActivityCoreRepository activityCoreRepository;

    @Test
    void uniqueIndexRejectsACaseInsensitiveDuplicateNameAndIsTranslated() {
        // The repository does not check first, so this exercises the database safety net directly.
        activityCoreRepository.save(activity("Maimai"));

        assertThatThrownBy(() -> activityCoreRepository.save(activity("maimai")))
                .isInstanceOf(ActivityNameAlreadyTakenException.class);
    }

    private static Activity activity(String name) {
        return ActivityBuilder.builder()
                .name(name)
                .capacity(2)
                .minimumCycleSeconds(60)
                .enabled(true)
                .build();
    }
}

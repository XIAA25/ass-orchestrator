package com.ass.queue;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ass.domain.queue.Activity;
import com.ass.domain.queue.ActivityBuilder;
import com.ass.exceptions.ActivityNameAlreadyTakenException;
import com.ass.exceptions.ActivityNotFoundException;
import com.ass.exceptions.InvalidActivityException;
import com.ass.genericrepositories.ActivityCoreRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class QueueFacadeImplTest {

    private static final Activity MAIMAI = activity(1L, "maimai", 2, 60, true);

    @Mock
    private ActivityCoreRepository activityCoreRepository;

    @InjectMocks
    private QueueFacadeImpl queueFacadeImpl;

    @Captor
    private ArgumentCaptor<Activity> savedActivity;

    @Test
    void listsDelegateToTheRepository() {
        when(activityCoreRepository.findAllEnabled()).thenReturn(List.of(MAIMAI));
        when(activityCoreRepository.findAll()).thenReturn(List.of(MAIMAI));

        assertThat(queueFacadeImpl.listEnabledActivities()).containsExactly(MAIMAI);
        assertThat(queueFacadeImpl.listAllActivities()).containsExactly(MAIMAI);
    }

    @Test
    void getUnknownActivityFails() {
        when(activityCoreRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> queueFacadeImpl.getActivity(9L))
                .isInstanceOf(ActivityNotFoundException.class)
                .hasMessage("Activity with id 9 not found");
    }

    @Test
    void createTrimsTheNameStartsOnAndIgnoresAnyGivenIdOrFlag() {
        when(activityCoreRepository.findByNameIgnoreCase("maimai")).thenReturn(Optional.empty());
        when(activityCoreRepository.save(any(Activity.class))).thenReturn(MAIMAI);

        Activity created = queueFacadeImpl.createActivity(activity(99L, "  maimai ", 2, 60, false));

        verify(activityCoreRepository).save(savedActivity.capture());
        assertThat(savedActivity.getValue())
                .usingRecursiveComparison()
                .isEqualTo(activity(null, "maimai", 2, 60, true));
        assertThat(created).isEqualTo(MAIMAI);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "an-activity-name-that-is-longer-than-fifty-characters"})
    void createRejectsInvalidName(String name) {
        assertThatThrownBy(() -> queueFacadeImpl.createActivity(activity(null, name, 2, 60, true)))
                .isInstanceOf(InvalidActivityException.class)
                .hasMessageContaining("Name");
        verify(activityCoreRepository, never()).save(any(Activity.class));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, 101})
    void createRejectsCapacityOutOfRange(int capacity) {
        assertThatThrownBy(() -> queueFacadeImpl.createActivity(activity(null, "maimai", capacity, 60, true)))
                .isInstanceOf(InvalidActivityException.class)
                .hasMessageContaining("Capacity");
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 3601})
    void createRejectsMinimumCycleTimeOutOfRange(int minimumCycleSeconds) {
        assertThatThrownBy(() -> queueFacadeImpl.createActivity(activity(null, "maimai", 2, minimumCycleSeconds, true)))
                .isInstanceOf(InvalidActivityException.class)
                .hasMessageContaining("Minimum cycle time");
    }

    @Test
    void createAcceptsTheBoundaryValues() {
        when(activityCoreRepository.findByNameIgnoreCase(any(String.class))).thenReturn(Optional.empty());
        when(activityCoreRepository.save(any(Activity.class))).thenReturn(MAIMAI);

        queueFacadeImpl.createActivity(activity(null, "a", 1, 0, true));
        queueFacadeImpl.createActivity(activity(null, "b".repeat(50), 100, 3600, true));
    }

    @Test
    void createRejectsANameTakenIgnoringCase() {
        when(activityCoreRepository.findByNameIgnoreCase("MAIMAI")).thenReturn(Optional.of(MAIMAI));

        assertThatThrownBy(() -> queueFacadeImpl.createActivity(activity(null, "MAIMAI", 2, 60, true)))
                .isInstanceOf(ActivityNameAlreadyTakenException.class);
        verify(activityCoreRepository, never()).save(any(Activity.class));
    }

    @Test
    void updateReplacesEveryEditableFieldIncludingOnOff() {
        when(activityCoreRepository.findById(1L)).thenReturn(Optional.of(MAIMAI));
        when(activityCoreRepository.findByNameIgnoreCase("chunithm")).thenReturn(Optional.empty());
        when(activityCoreRepository.save(any(Activity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Activity updated = queueFacadeImpl.updateActivity(1L, activity(null, " chunithm ", 1, 30, false));

        assertThat(updated).usingRecursiveComparison().isEqualTo(activity(1L, "chunithm", 1, 30, false));
    }

    @Test
    void updateMayChangeTheCapitalisationOfItsOwnName() {
        when(activityCoreRepository.findById(1L)).thenReturn(Optional.of(MAIMAI));
        when(activityCoreRepository.findByNameIgnoreCase("MaiMai")).thenReturn(Optional.of(MAIMAI));
        when(activityCoreRepository.save(any(Activity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(queueFacadeImpl
                        .updateActivity(1L, activity(null, "MaiMai", 2, 60, true))
                        .name())
                .isEqualTo("MaiMai");
    }

    @Test
    void updateRejectsTheNameOfAnotherActivity() {
        when(activityCoreRepository.findById(2L)).thenReturn(Optional.of(activity(2L, "chunithm", 1, 30, true)));
        when(activityCoreRepository.findByNameIgnoreCase("maimai")).thenReturn(Optional.of(MAIMAI));

        assertThatThrownBy(() -> queueFacadeImpl.updateActivity(2L, activity(null, "maimai", 1, 30, true)))
                .isInstanceOf(ActivityNameAlreadyTakenException.class);
        verify(activityCoreRepository, never()).save(any(Activity.class));
    }

    @Test
    void updateOfAnUnknownActivityFails() {
        when(activityCoreRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> queueFacadeImpl.updateActivity(9L, activity(null, "maimai", 2, 60, true)))
                .isInstanceOf(ActivityNotFoundException.class);
    }

    private static Activity activity(Long id, String name, int capacity, int minimumCycleSeconds, boolean enabled) {
        return ActivityBuilder.builder()
                .id(id)
                .name(name)
                .capacity(capacity)
                .minimumCycleSeconds(minimumCycleSeconds)
                .enabled(enabled)
                .build();
    }
}

package com.ass.queue;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ass.domain.queue.Activity;
import com.ass.domain.queue.ActivityBuilder;
import com.ass.domain.queue.ActivityOverview;
import com.ass.domain.queue.ActivityOverviewBuilder;
import com.ass.domain.queue.ActivityQueue;
import com.ass.domain.queue.ActivityQueueBuilder;
import com.ass.domain.queue.ArcadeSession;
import com.ass.domain.queue.ArcadeSessionBuilder;
import com.ass.domain.queue.QueueSettings;
import com.ass.domain.queue.QueueStatus;
import com.ass.domain.queue.QueueStatusBuilder;
import com.ass.domain.queue.SessionSummary;
import com.ass.domain.queue.SessionSummaryBuilder;
import com.ass.exceptions.ActivityNameAlreadyTakenException;
import com.ass.exceptions.ActivityNotFoundException;
import com.ass.exceptions.InvalidActivityException;
import com.ass.exceptions.InvalidQueueSettingsException;
import com.ass.genericrepositories.ActivityCoreRepository;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class QueueFacadeImplTest {

    private static final Activity MAIMAI = activity(1L, "maimai", 2, 60, true);

    @Mock
    private ActivityCoreRepository activityCoreRepository;

    @Mock
    private QueueService queueService;

    @Mock
    private SessionHistoryService sessionHistoryService;

    @InjectMocks
    private QueueFacadeImpl queueFacadeImpl;

    @Captor
    private ArgumentCaptor<Activity> savedActivity;

    @Test
    void listsDelegate() {
        ActivityOverview overview = ActivityOverviewBuilder.builder()
                .activity(MAIMAI)
                .playingCount(1)
                .build();
        when(queueService.listEnabledActivities()).thenReturn(List.of(overview));
        when(activityCoreRepository.findAll()).thenReturn(List.of(MAIMAI));

        assertThat(queueFacadeImpl.listEnabledActivities()).containsExactly(overview);
        assertThat(queueFacadeImpl.listAllActivities()).containsExactly(MAIMAI);
    }

    @Test
    void queueActionsDelegateToTheQueueService() {
        ActivityQueue queue = ActivityQueueBuilder.builder()
                .activityId(1L)
                .playing(List.of())
                .offered(List.of())
                .waiting(List.of())
                .build();
        when(queueService.getQueue(1L)).thenReturn(queue);
        when(queueService.join(1L, 5L)).thenReturn(queue);
        when(queueService.leave(1L, 5L)).thenReturn(queue);
        when(queueService.accept(1L, 5L)).thenReturn(queue);
        when(queueService.skip(1L, 5L)).thenReturn(queue);
        when(queueService.done(1L, 5L)).thenReturn(queue);

        assertThat(queueFacadeImpl.getQueue(1L)).isSameAs(queue);
        assertThat(queueFacadeImpl.join(1L, 5L)).isSameAs(queue);
        assertThat(queueFacadeImpl.leave(1L, 5L)).isSameAs(queue);
        assertThat(queueFacadeImpl.accept(1L, 5L)).isSameAs(queue);
        assertThat(queueFacadeImpl.skip(1L, 5L)).isSameAs(queue);
        assertThat(queueFacadeImpl.done(1L, 5L)).isSameAs(queue);
    }

    @Test
    void pauseAndAdminActionsDelegateToTheQueueService() {
        QueueStatus status = QueueStatusBuilder.builder().build();
        ActivityQueue queue = ActivityQueueBuilder.builder()
                .activityId(1L)
                .playing(List.of())
                .offered(List.of())
                .waiting(List.of())
                .build();
        when(queueService.getStatus()).thenReturn(status);
        when(queueService.pause()).thenReturn(status);
        when(queueService.resume()).thenReturn(status);
        when(queueService.kick(1L, 5L)).thenReturn(queue);
        when(queueService.add(1L, 5L)).thenReturn(queue);
        when(queueService.setPlaying(1L, 5L)).thenReturn(queue);

        assertThat(queueFacadeImpl.getStatus()).isSameAs(status);
        assertThat(queueFacadeImpl.pause()).isSameAs(status);
        assertThat(queueFacadeImpl.resume()).isSameAs(status);
        assertThat(queueFacadeImpl.kick(1L, 5L)).isSameAs(queue);
        assertThat(queueFacadeImpl.add(1L, 5L)).isSameAs(queue);
        assertThat(queueFacadeImpl.setPlaying(1L, 5L)).isSameAs(queue);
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
        // The queue lock must come before every read of the transaction (ADR-007).
        InOrder order = inOrder(activityCoreRepository, queueService);
        order.verify(queueService).lockQueuesWhileNotPaused();
        order.verify(activityCoreRepository).findById(1L);
        order.verify(activityCoreRepository).save(any(Activity.class));
        order.verify(queueService).applyActivityChange(updated);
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
        verify(queueService, never()).applyActivityChange(any(Activity.class));
    }

    @Test
    void updateOfAnUnknownActivityFails() {
        when(activityCoreRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> queueFacadeImpl.updateActivity(9L, activity(null, "maimai", 2, 60, true)))
                .isInstanceOf(ActivityNotFoundException.class);
    }

    @Test
    void sessionActionsDelegate() {
        ArcadeSession session = ArcadeSessionBuilder.builder().id(3L).build();
        SessionSummary summary = SessionSummaryBuilder.builder()
                .session(session)
                .totals(List.of())
                .build();
        when(queueService.startSession()).thenReturn(session);
        when(queueService.endSession()).thenReturn(session);
        when(sessionHistoryService.listSessions()).thenReturn(List.of(session));
        when(sessionHistoryService.getSessionSummary(3L)).thenReturn(summary);
        when(sessionHistoryService.getCurrentSessionSummary()).thenReturn(summary);

        assertThat(queueFacadeImpl.startSession()).isSameAs(session);
        assertThat(queueFacadeImpl.endSession()).isSameAs(session);
        assertThat(queueFacadeImpl.listSessions()).containsExactly(session);
        assertThat(queueFacadeImpl.getSessionSummary(3L)).isSameAs(summary);
        assertThat(queueFacadeImpl.getCurrentSessionSummary()).isSameAs(summary);
    }

    @Test
    void queueSettingsAreReadAndValidSettingsSaved() {
        QueueSettings settings = new QueueSettings(90, 20, 0, 0, 100);
        when(queueService.getSettings()).thenReturn(settings);
        when(queueService.updateSettings(settings)).thenReturn(settings);

        assertThat(queueFacadeImpl.getQueueSettings()).isEqualTo(settings);
        assertThat(queueFacadeImpl.updateQueueSettings(settings)).isEqualTo(settings);
    }

    @Test
    void queueSettingsAcceptTheEdgesOfEveryRange() {
        queueFacadeImpl.updateQueueSettings(new QueueSettings(30, 10, 0, 0, 100));
        queueFacadeImpl.updateQueueSettings(new QueueSettings(600, 300, 300, 10, 100));

        verify(queueService).updateSettings(new QueueSettings(30, 10, 0, 0, 100));
        verify(queueService).updateSettings(new QueueSettings(600, 300, 300, 10, 100));
    }

    @ParameterizedTest
    @MethodSource("invalidQueueSettings")
    void queueSettingsOutOfRangeAreRejectedAndNotSaved(QueueSettings settings, String detail) {
        assertThatThrownBy(() -> queueFacadeImpl.updateQueueSettings(settings))
                .isInstanceOf(InvalidQueueSettingsException.class)
                .hasMessage(detail);
        verify(queueService, never()).updateSettings(any());
    }

    static Stream<Arguments> invalidQueueSettings() {
        String turnOffer = "Time to accept a turn must be between 30 and 600 seconds";
        String crossActivity = "Time to accept while playing elsewhere must be between 10 and 300 seconds";
        String cooldown = "Courtesy cooldown must be between 0 and 300 seconds";
        String coins = "Coins per cycle must be between 0 and 1000000";
        String catchUp = "Maximum catch-up must be between 0 and 10 cycles";
        return Stream.of(
                Arguments.of(new QueueSettings(29, 10, 10, 1, 100), turnOffer),
                Arguments.of(new QueueSettings(601, 30, 10, 1, 100), turnOffer),
                Arguments.of(new QueueSettings(120, 9, 10, 1, 100), crossActivity),
                Arguments.of(new QueueSettings(600, 301, 10, 1, 100), crossActivity),
                Arguments.of(
                        new QueueSettings(40, 50, 10, 1, 100),
                        "Time to accept while playing elsewhere cannot be longer than the time to accept a turn"),
                Arguments.of(new QueueSettings(120, 30, -1, 1, 100), cooldown),
                Arguments.of(new QueueSettings(120, 30, 301, 1, 100), cooldown),
                Arguments.of(new QueueSettings(120, 30, 10, -1, 100), catchUp),
                Arguments.of(new QueueSettings(120, 30, 10, 11, 100), catchUp),
                Arguments.of(new QueueSettings(120, 30, 10, 1, -1), coins),
                Arguments.of(new QueueSettings(120, 30, 10, 1, 1_000_001), coins));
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

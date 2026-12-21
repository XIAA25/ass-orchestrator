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
import com.ass.domain.queue.QueueStatus;
import com.ass.domain.queue.QueueStatusBuilder;
import com.ass.domain.queue.SessionSummary;
import com.ass.domain.queue.SessionSummaryBuilder;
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

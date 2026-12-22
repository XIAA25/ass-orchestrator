package com.ass.queue;

import com.ass.domain.queue.Activity;
import com.ass.domain.queue.ArcadeSession;
import com.ass.domain.queue.CycleTotals;
import com.ass.domain.queue.PlayerCycleTotals;
import com.ass.domain.queue.PlayerCycleTotalsBuilder;
import com.ass.domain.queue.SessionSummary;
import com.ass.domain.queue.SessionSummaryBuilder;
import com.ass.domain.user.User;
import com.ass.exceptions.ArcadeSessionNotFoundException;
import com.ass.genericrepositories.ActivityCoreRepository;
import com.ass.genericrepositories.ArcadeSessionCoreRepository;
import com.ass.genericrepositories.PlayCoreRepository;
import com.ass.services.UserService;
import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read-only history of the sessions and their plays: changes nothing, so it takes no queue lock. */
@Service
public class SessionHistoryService {

    private static final Comparator<PlayerCycleTotals> DISPLAY_ORDER = Comparator.comparing(
                    PlayerCycleTotals::username, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(PlayerCycleTotals::activityName, String.CASE_INSENSITIVE_ORDER);

    @Autowired
    private ArcadeSessionCoreRepository arcadeSessionCoreRepository;

    @Autowired
    private PlayCoreRepository playCoreRepository;

    @Autowired
    private ActivityCoreRepository activityCoreRepository;

    @Autowired
    private UserService userService;

    @Transactional(readOnly = true)
    public List<ArcadeSession> listSessions() {
        return arcadeSessionCoreRepository.findAll();
    }

    @Transactional(readOnly = true)
    public SessionSummary getSessionSummary(long sessionId) {
        return summarize(arcadeSessionCoreRepository
                .findById(sessionId)
                .orElseThrow(() -> new ArcadeSessionNotFoundException(sessionId)));
    }

    @Transactional(readOnly = true)
    public SessionSummary getCurrentSessionSummary() {
        return summarize(
                arcadeSessionCoreRepository.findRunning().orElseThrow(ArcadeSessionNotFoundException::noneRunning));
    }

    @Transactional(readOnly = true)
    public List<CycleTotals> sumCycles(Collection<Long> userIds) {
        return playCoreRepository.sumCountedPlaysOfUsers(userIds);
    }

    @Transactional(readOnly = true)
    public List<CycleTotals> sumCyclesAfter(long userId, Instant after) {
        return playCoreRepository.sumCountedPlaysOfUserAfter(userId, after);
    }

    // Totals come from the session's counted plays, so a new session starts at zero by construction.
    private SessionSummary summarize(ArcadeSession session) {
        List<CycleTotals> totals = playCoreRepository.sumCountedPlaysOfSession(session.id());
        Map<Long, String> usernames =
                userService
                        .findAllByIds(totals.stream()
                                .map(CycleTotals::userId)
                                .distinct()
                                .toList())
                        .stream()
                        .collect(Collectors.toMap(User::id, User::username));
        Map<Long, String> activityNames =
                activityCoreRepository.findAll().stream().collect(Collectors.toMap(Activity::id, Activity::name));
        return SessionSummaryBuilder.builder()
                .session(session)
                .totals(totals.stream()
                        .map(total -> PlayerCycleTotalsBuilder.builder()
                                .userId(total.userId())
                                .username(usernames.get(total.userId()))
                                .activityId(total.activityId())
                                .activityName(activityNames.get(total.activityId()))
                                .cycles(total.cycles())
                                .playedSeconds(total.playedSeconds())
                                .build())
                        .sorted(DISPLAY_ORDER)
                        .toList())
                .build();
    }
}

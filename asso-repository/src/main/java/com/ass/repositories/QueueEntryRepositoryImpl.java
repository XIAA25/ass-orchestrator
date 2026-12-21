package com.ass.repositories;

import com.ass.domain.queue.QueueEntry;
import com.ass.domain.queue.QueueEntryStatus;
import com.ass.entities.QueueEntryEntity;
import com.ass.entitymappers.QueueEntryEntityMapper;
import com.ass.genericrepositories.QueueEntryCoreRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class QueueEntryRepositoryImpl implements QueueEntryCoreRepository {

    // Arbitrary but fixed: the one key every queue change locks on. Any other advisory lock in this
    // database must use a different key.
    static final long QUEUE_LOCK_KEY = 7_301_001L;

    @Autowired
    private QueueEntryRepository queueEntryRepository;

    @Autowired
    private QueueEntryEntityMapper queueEntryEntityMapper;

    @Override
    public void lockAllQueues() {
        queueEntryRepository.lockWithAdvisoryLock(QUEUE_LOCK_KEY);
    }

    @Override
    public List<QueueEntry> findAll() {
        return queueEntryRepository.findAllInQueueOrder().stream()
                .map(queueEntryEntityMapper::toDomain)
                .toList();
    }

    @Override
    public List<QueueEntry> findByActivityId(long activityId) {
        return queueEntryRepository.findByActivityIdInQueueOrder(activityId).stream()
                .map(queueEntryEntityMapper::toDomain)
                .toList();
    }

    @Override
    public Optional<QueueEntry> findByActivityIdAndUserId(long activityId, long userId) {
        return queueEntryRepository
                .findByActivityIdAndUserId(activityId, userId)
                .map(queueEntryEntityMapper::toDomain);
    }

    @Override
    public Optional<QueueEntry> findFirstExpiredOffer(Instant now) {
        return queueEntryRepository.findOffersExpiredAt(QueueEntryStatus.OFFERED, now).stream()
                .findFirst()
                .map(queueEntryEntityMapper::toDomain);
    }

    @Override
    public Map<Long, Integer> countPlayingByActivity() {
        Map<Long, Integer> counts = new HashMap<>();
        for (Object[] row : queueEntryRepository.countByActivityIdWithStatus(QueueEntryStatus.PLAYING)) {
            counts.put((Long) row[0], ((Long) row[1]).intValue());
        }
        return counts;
    }

    @Override
    public void saveAll(List<QueueEntry> queueEntries) {
        // Existing entries are loaded in one query and updated in place, keeping their created timestamp.
        Map<Long, QueueEntryEntity> existing =
                queueEntryRepository
                        .findAllById(queueEntries.stream()
                                .map(QueueEntry::id)
                                .filter(id -> id != null)
                                .toList())
                        .stream()
                        .collect(Collectors.toMap(QueueEntryEntity::getId, Function.identity()));
        List<QueueEntryEntity> toSave = new ArrayList<>();
        for (QueueEntry queueEntry : queueEntries) {
            if (queueEntry.id() == null) {
                toSave.add(queueEntryEntityMapper.toEntity(queueEntry));
            } else {
                QueueEntryEntity queueEntryEntity = existing.get(queueEntry.id());
                queueEntryEntityMapper.copyToEntity(queueEntry, queueEntryEntity);
                toSave.add(queueEntryEntity);
            }
        }
        queueEntryRepository.saveAll(toSave);
    }

    @Override
    public void deleteAll(List<QueueEntry> queueEntries) {
        queueEntryRepository.deleteAllByIdInBatch(
                queueEntries.stream().map(QueueEntry::id).toList());
    }

    @Override
    public void shiftTimers(Duration duration) {
        queueEntryRepository.shiftTimersBySeconds(duration.toNanos() / 1e9);
    }
}

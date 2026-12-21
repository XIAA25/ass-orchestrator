package com.ass.repositories;

import com.ass.entities.QueueStateEntity;
import com.ass.genericrepositories.QueueStateCoreRepository;
import java.time.Instant;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class QueueStateRepositoryImpl implements QueueStateCoreRepository {

    @Autowired
    private QueueStateRepository queueStateRepository;

    @Override
    public Optional<Instant> findPausedSince() {
        return Optional.ofNullable(theState().getPausedSince());
    }

    @Override
    public void setPausedSince(Instant pausedSince) {
        QueueStateEntity queueStateEntity = theState();
        queueStateEntity.setPausedSince(pausedSince);
        queueStateRepository.saveAndFlush(queueStateEntity);
    }

    private QueueStateEntity theState() {
        return queueStateRepository
                .findTheState()
                .orElseThrow(
                        () -> new IllegalStateException("The queue_state row is missing (created by migration V4)"));
    }
}

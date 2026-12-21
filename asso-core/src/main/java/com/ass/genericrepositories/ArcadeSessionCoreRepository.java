package com.ass.genericrepositories;

import com.ass.domain.queue.ArcadeSession;
import java.util.List;
import java.util.Optional;

public interface ArcadeSessionCoreRepository {

    /** The session that has not ended. There is at most one, kept so by the application under the queue lock. */
    Optional<ArcadeSession> findRunning();

    Optional<ArcadeSession> findById(long id);

    /** Newest first. */
    List<ArcadeSession> findAll();

    /** Inserts a new session (null id) or updates an existing one. */
    ArcadeSession save(ArcadeSession arcadeSession);
}

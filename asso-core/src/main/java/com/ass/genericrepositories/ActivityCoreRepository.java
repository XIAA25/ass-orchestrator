package com.ass.genericrepositories;

import com.ass.domain.queue.Activity;
import java.util.List;
import java.util.Optional;

public interface ActivityCoreRepository {

    /** Sorted by name, ignoring case. */
    List<Activity> findAll();

    /** Only the activities that are on, sorted by name, ignoring case. */
    List<Activity> findAllEnabled();

    Optional<Activity> findById(long id);

    Optional<Activity> findByNameIgnoreCase(String name);

    /**
     * Inserts a new activity (null id) or updates an existing one. Throws
     * {@link com.ass.exceptions.ActivityNameAlreadyTakenException} when the database's case-insensitive
     * unique index rejects the name.
     */
    Activity save(Activity activity);
}

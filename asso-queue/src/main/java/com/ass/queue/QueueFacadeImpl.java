package com.ass.queue;

import com.ass.domain.queue.Activity;
import com.ass.domain.queue.ActivityBuilder;
import com.ass.exceptions.ActivityNameAlreadyTakenException;
import com.ass.exceptions.ActivityNotFoundException;
import com.ass.exceptions.InvalidActivityException;
import com.ass.facades.QueueFacade;
import com.ass.genericrepositories.ActivityCoreRepository;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class QueueFacadeImpl implements QueueFacade {

    static final int NAME_MAX_LENGTH = 50;
    static final int CAPACITY_MIN = 1;
    static final int CAPACITY_MAX = 100;
    static final int MINIMUM_CYCLE_SECONDS_MAX = 3600;

    @Autowired
    private ActivityCoreRepository activityCoreRepository;

    @Override
    public List<Activity> listEnabledActivities() {
        return activityCoreRepository.findAllEnabled();
    }

    @Override
    public List<Activity> listAllActivities() {
        return activityCoreRepository.findAll();
    }

    @Override
    public Activity getActivity(long id) {
        return activityCoreRepository.findById(id).orElseThrow(() -> new ActivityNotFoundException(id));
    }

    @Override
    public Activity createActivity(Activity activity) {
        String name = validate(activity);
        rejectNameTakenByAnotherActivity(name, null);
        return activityCoreRepository.save(ActivityBuilder.builder()
                .name(name)
                .capacity(activity.capacity())
                .minimumCycleSeconds(activity.minimumCycleSeconds())
                .enabled(true)
                .build());
    }

    @Override
    public Activity updateActivity(long id, Activity activity) {
        getActivity(id);
        String name = validate(activity);
        rejectNameTakenByAnotherActivity(name, id);
        return activityCoreRepository.save(ActivityBuilder.builder()
                .id(id)
                .name(name)
                .capacity(activity.capacity())
                .minimumCycleSeconds(activity.minimumCycleSeconds())
                .enabled(activity.enabled())
                .build());
    }

    /** Validates the editable fields and returns the trimmed name to store. */
    private static String validate(Activity activity) {
        String name = activity.name() == null ? "" : activity.name().trim();
        if (name.isEmpty() || name.length() > NAME_MAX_LENGTH) {
            throw new InvalidActivityException("Name must be 1 to " + NAME_MAX_LENGTH + " characters long");
        }
        if (activity.capacity() < CAPACITY_MIN || activity.capacity() > CAPACITY_MAX) {
            throw new InvalidActivityException("Capacity must be between " + CAPACITY_MIN + " and " + CAPACITY_MAX);
        }
        if (activity.minimumCycleSeconds() < 0 || activity.minimumCycleSeconds() > MINIMUM_CYCLE_SECONDS_MAX) {
            throw new InvalidActivityException(
                    "Minimum cycle time must be between 0 and " + MINIMUM_CYCLE_SECONDS_MAX + " seconds");
        }
        return name;
    }

    // Gives a clear error in the common case. Renaming an activity to its own name with different
    // capitalisation is allowed. The database's unique index covers concurrent writes.
    private void rejectNameTakenByAnotherActivity(String name, Long ownId) {
        boolean takenByAnotherActivity = activityCoreRepository
                .findByNameIgnoreCase(name)
                .filter(sameName -> !sameName.id().equals(ownId))
                .isPresent();
        if (takenByAnotherActivity) {
            throw new ActivityNameAlreadyTakenException(name);
        }
    }
}

package com.ass.entitymappers;

import com.ass.domain.queue.Activity;
import com.ass.domain.queue.ActivityBuilder;
import com.ass.entities.ActivityEntity;
import org.springframework.stereotype.Component;

@Component
public class ActivityEntityMapper {

    public Activity toDomain(ActivityEntity activityEntity) {
        return ActivityBuilder.builder()
                .id(activityEntity.getId())
                .name(activityEntity.getName())
                .capacity(activityEntity.getCapacity())
                .minimumCycleSeconds(activityEntity.getMinimumCycleSeconds())
                .coinsPerCycle(activityEntity.getCoinsPerCycle())
                .enabled(activityEntity.isEnabled())
                .build();
    }

    /** For a new activity (null id). */
    public ActivityEntity toEntity(Activity activity) {
        ActivityEntity activityEntity = new ActivityEntity();
        copyToEntity(activity, activityEntity);
        return activityEntity;
    }

    /**
     * Copies the editable fields onto an entity loaded from the database. Updating the loaded entity,
     * instead of saving a new object with the same id, keeps its created timestamp intact.
     */
    public void copyToEntity(Activity activity, ActivityEntity activityEntity) {
        activityEntity.setName(activity.name());
        activityEntity.setCapacity(activity.capacity());
        activityEntity.setMinimumCycleSeconds(activity.minimumCycleSeconds());
        activityEntity.setCoinsPerCycle(activity.coinsPerCycle());
        activityEntity.setEnabled(activity.enabled());
    }
}

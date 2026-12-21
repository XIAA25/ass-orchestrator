package com.ass.repositories;

import com.ass.domain.queue.Activity;
import com.ass.entities.ActivityEntity;
import com.ass.entitymappers.ActivityEntityMapper;
import com.ass.exceptions.ActivityNameAlreadyTakenException;
import com.ass.exceptions.ActivityNotFoundException;
import com.ass.genericrepositories.ActivityCoreRepository;
import java.util.List;
import java.util.Optional;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

@Repository
public class ActivityRepositoryImpl implements ActivityCoreRepository {

    static final String NAME_UNIQUE_INDEX = "ux_queue_activity_name_lower";

    @Autowired
    private ActivityRepository activityRepository;

    @Autowired
    private ActivityEntityMapper activityEntityMapper;

    @Override
    public List<Activity> findAll() {
        return activityRepository.findAllOrderByName().stream()
                .map(activityEntityMapper::toDomain)
                .toList();
    }

    @Override
    public List<Activity> findAllEnabled() {
        return activityRepository.findAllEnabledOrderByName().stream()
                .map(activityEntityMapper::toDomain)
                .toList();
    }

    @Override
    public Optional<Activity> findById(long id) {
        return activityRepository.findById(id).map(activityEntityMapper::toDomain);
    }

    @Override
    public Optional<Activity> findByNameIgnoreCase(String name) {
        return activityRepository.findByNameIgnoreCase(name).map(activityEntityMapper::toDomain);
    }

    @Override
    public Activity save(Activity activity) {
        ActivityEntity activityEntity;
        if (activity.id() == null) {
            activityEntity = activityEntityMapper.toEntity(activity);
        } else {
            activityEntity = activityRepository
                    .findById(activity.id())
                    .orElseThrow(() -> new ActivityNotFoundException(activity.id()));
            activityEntityMapper.copyToEntity(activity, activityEntity);
        }
        try {
            // Flush now so a unique-index violation surfaces here, where it can be translated.
            return activityEntityMapper.toDomain(activityRepository.saveAndFlush(activityEntity));
        } catch (DataIntegrityViolationException e) {
            if (e.getCause() instanceof ConstraintViolationException constraintViolation
                    && NAME_UNIQUE_INDEX.equalsIgnoreCase(constraintViolation.getConstraintName())) {
                throw new ActivityNameAlreadyTakenException(activity.name());
            }
            throw e;
        }
    }
}

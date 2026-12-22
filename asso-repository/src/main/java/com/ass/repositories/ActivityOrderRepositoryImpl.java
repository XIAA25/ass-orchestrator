package com.ass.repositories;

import com.ass.entities.ActivityOrderEntity;
import com.ass.genericrepositories.ActivityOrderCoreRepository;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class ActivityOrderRepositoryImpl implements ActivityOrderCoreRepository {

    @Autowired
    private ActivityOrderRepository activityOrderRepository;

    @Override
    public List<Long> findActivityIdsInOrder(long userId) {
        return activityOrderRepository.findActivityIdsByUserId(userId);
    }

    @Override
    public void replace(long userId, List<Long> activityIds) {
        activityOrderRepository.deleteByUserId(userId);
        List<ActivityOrderEntity> places = new ArrayList<>();
        for (int index = 0; index < activityIds.size(); index++) {
            places.add(ActivityOrderEntity.builder()
                    .userId(userId)
                    .activityId(activityIds.get(index))
                    .position(index + 1)
                    .build());
        }
        activityOrderRepository.saveAll(places);
    }
}

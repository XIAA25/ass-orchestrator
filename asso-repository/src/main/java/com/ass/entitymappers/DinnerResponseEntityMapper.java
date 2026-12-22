package com.ass.entitymappers;

import com.ass.domain.dinner.DinnerResponse;
import com.ass.domain.dinner.DinnerResponseBuilder;
import com.ass.entities.DinnerResponseEntity;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

// The three choices are columns in the database and a list, favourite first, in the domain.
@Component
public class DinnerResponseEntityMapper {

    public DinnerResponse toDomain(DinnerResponseEntity dinnerResponseEntity) {
        return DinnerResponseBuilder.builder()
                .userId(dinnerResponseEntity.getUserId())
                .choiceIds(Stream.of(
                                dinnerResponseEntity.getFirstChoiceId(),
                                dinnerResponseEntity.getSecondChoiceId(),
                                dinnerResponseEntity.getThirdChoiceId())
                        .filter(Objects::nonNull)
                        .toList())
                .optedOut(dinnerResponseEntity.isOptedOut())
                .orderRestaurantId(dinnerResponseEntity.getOrderRestaurantId())
                .orderText(dinnerResponseEntity.getOrderText())
                .build();
    }

    /** Copies the answer onto a new or loaded row; the row's poll and user stay as they are. */
    public void copyToEntity(DinnerResponse dinnerResponse, DinnerResponseEntity dinnerResponseEntity) {
        List<Long> choiceIds = dinnerResponse.choiceIds();
        dinnerResponseEntity.setFirstChoiceId(choice(choiceIds, 0));
        dinnerResponseEntity.setSecondChoiceId(choice(choiceIds, 1));
        dinnerResponseEntity.setThirdChoiceId(choice(choiceIds, 2));
        dinnerResponseEntity.setOptedOut(dinnerResponse.optedOut());
        dinnerResponseEntity.setOrderRestaurantId(dinnerResponse.orderRestaurantId());
        dinnerResponseEntity.setOrderText(dinnerResponse.orderText());
    }

    private static Long choice(List<Long> choiceIds, int index) {
        return index < choiceIds.size() ? choiceIds.get(index) : null;
    }
}

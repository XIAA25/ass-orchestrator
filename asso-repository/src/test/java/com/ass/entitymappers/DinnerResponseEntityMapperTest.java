package com.ass.entitymappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.dinner.DinnerResponse;
import com.ass.domain.dinner.DinnerResponseBuilder;
import com.ass.entities.DinnerResponseEntity;
import java.util.List;
import java.util.stream.LongStream;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DinnerResponseEntityMapperTest {

    @InjectMocks
    private DinnerResponseEntityMapper dinnerResponseEntityMapper;

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3})
    void everyFieldSurvivesTheRoundTripWhateverTheNumberOfChoices(int choices) {
        List<Long> choiceIds =
                LongStream.rangeClosed(1, choices).map(id -> 10 - id).boxed().toList();
        DinnerResponse dinnerResponse = DinnerResponseBuilder.builder()
                .userId(5)
                .choiceIds(choiceIds)
                .optedOut(true)
                .orderRestaurantId(9L)
                .orderText("a pizza")
                .build();
        // A row that held three other choices: the ones not chosen any more must go.
        DinnerResponseEntity dinnerResponseEntity = DinnerResponseEntity.builder()
                .userId(5)
                .firstChoiceId(1L)
                .secondChoiceId(2L)
                .thirdChoiceId(3L)
                .build();

        dinnerResponseEntityMapper.copyToEntity(dinnerResponse, dinnerResponseEntity);

        assertThat(dinnerResponseEntityMapper.toDomain(dinnerResponseEntity))
                .usingRecursiveComparison()
                .isEqualTo(dinnerResponse);
    }
}

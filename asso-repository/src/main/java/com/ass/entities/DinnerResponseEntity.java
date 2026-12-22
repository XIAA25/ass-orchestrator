package com.ass.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// At most one row per poll and user, kept so by the application under the dinner lock.
@Entity
@Table(name = "dinner_response")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class DinnerResponseEntity extends BaseEntity {

    @Column(name = "poll_id", nullable = false)
    private long pollId;

    @Column(name = "user_id", nullable = false)
    private long userId;

    @Column(name = "first_choice_id")
    private Long firstChoiceId;

    @Column(name = "second_choice_id")
    private Long secondChoiceId;

    @Column(name = "third_choice_id")
    private Long thirdChoiceId;

    @Column(name = "opted_out", nullable = false)
    private boolean optedOut;

    @Column(name = "order_restaurant_id")
    private Long orderRestaurantId;

    @Column(name = "order_text", length = 500)
    private String orderText;
}

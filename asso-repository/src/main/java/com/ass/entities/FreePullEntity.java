package com.ass.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Rows are only added: the sum of the amounts is what the player has left.
@Entity
@Table(name = "gacha_free_pull")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class FreePullEntity extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private long userId;

    @Column(name = "amount", nullable = false)
    private int amount;
}

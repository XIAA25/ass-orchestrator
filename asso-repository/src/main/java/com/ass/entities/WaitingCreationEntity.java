package com.ass.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "gacha_waiting_creation")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class WaitingCreationEntity extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private long userId;

    @Column(name = "rarity_id", nullable = false)
    private long rarityId;
}

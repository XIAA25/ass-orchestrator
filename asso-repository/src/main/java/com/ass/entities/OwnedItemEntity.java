package com.ass.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "gacha_owned_item")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class OwnedItemEntity extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private long userId;

    @Column(name = "item_id", nullable = false)
    private long itemId;

    @Column(name = "unlocked_at", nullable = false)
    private Instant unlockedAt;
}

package com.ass.entities;

import com.ass.domain.gacha.GiftKind;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Formula;

// Only seenAt ever changes.
@Entity
@Table(name = "gacha_gift")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class GiftEntity extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private long userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "kind", nullable = false, length = 20)
    private GiftKind kind;

    @Column(name = "amount", nullable = false)
    private int amount;

    @Column(name = "rarity_id")
    private Long rarityId;

    // Only read, with the row.
    @Formula("(select r.name from gacha_rarity r where r.id = rarity_id)")
    private String rarityName;

    // Null until the player closes the notice about it. Written by GiftRepository.markSeen only.
    @Column(name = "seen_at")
    private Instant seenAt;
}

package com.ass.entities;

import com.ass.domain.gacha.RarityEffect;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "gacha_rarity")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class RarityEntity extends BaseEntity {

    @Column(name = "position", nullable = false)
    private int position;

    @Column(name = "name", nullable = false, length = 30)
    private String name;

    @Column(name = "color", nullable = false, length = 7)
    private String color;

    @Enumerated(EnumType.STRING)
    @Column(name = "effect", nullable = false, length = 20)
    private RarityEffect effect;

    @Column(name = "pull_chance", nullable = false)
    private int pullChance;

    @Column(name = "max_creation_chance", nullable = false)
    private int maxCreationChance;

    @Column(name = "duplicate_coins", nullable = false)
    private int duplicateCoins;
}

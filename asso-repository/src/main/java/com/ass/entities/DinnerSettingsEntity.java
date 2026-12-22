package com.ass.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Exactly one row, created by migration V14.
@Entity
@Table(name = "dinner_settings")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class DinnerSettingsEntity extends BaseEntity {

    @Column(name = "voting_minutes", nullable = false)
    private int votingMinutes;

    @Column(name = "ordering_minutes", nullable = false)
    private int orderingMinutes;
}

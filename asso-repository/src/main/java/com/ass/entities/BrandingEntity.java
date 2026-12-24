package com.ass.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Exactly one row, created by migration V7.
@Entity
@Table(name = "branding")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class BrandingEntity extends BaseEntity {

    @Column(name = "name", nullable = false, length = 40)
    private String name;

    @Column(name = "primary_color", nullable = false, length = 7)
    private String primaryColor;

    @Column(name = "secondary_color", nullable = false, length = 7)
    private String secondaryColor;

    @Column(name = "currency_name", nullable = false, length = 30)
    private String currencyName;

    @Column(name = "player_address", length = 200)
    private String playerAddress;

    @Column(name = "logo_image_id")
    private Long logoImageId;
}

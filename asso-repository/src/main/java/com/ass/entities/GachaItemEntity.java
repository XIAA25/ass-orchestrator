package com.ass.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Formula;

@Entity
@Table(name = "gacha_item")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class GachaItemEntity extends BaseEntity {

    @Column(name = "name", nullable = false, length = 60)
    private String name;

    @Column(name = "description", nullable = false, length = 500)
    private String description;

    @Column(name = "rarity_id", nullable = false)
    private long rarityId;

    @Column(name = "image_id", nullable = false)
    private long imageId;

    @Column(name = "author_id")
    private Long authorId;

    // Only read, with the row: a new row has none until it is loaded again.
    @Formula("(select u.username from app_user u where u.id = author_id)")
    private String authorName;
}

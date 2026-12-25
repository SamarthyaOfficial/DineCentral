package com.dinecentral.menu;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/**
 * Entity for `menu_items`.
 *
 * @ManyToOne = many items belong to ONE category. This side owns the foreign key
 * (@JoinColumn names the column). FetchType.LAZY means "don't load the Category row until
 * someone actually calls getCategory()". Lazy is the safe default; our repository uses
 * JOIN FETCH when we know we need the category, which avoids the N+1 query problem.
 */
@Entity
@Table(name = "menu_items")
public class MenuItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id")
    private Category category;

    private String name;
    private String description;
    private BigDecimal price; // exact decimal, never double, for money
    private boolean vegetarian;
    private boolean available;
    private String emoji;     // used to draw placeholder art
    private String imageUrl;  // path of a real photo, or null
    private String details;   // longer "what is this dish" text
    private String tasteTags; // comma-separated taste words, e.g. "spicy,tangy,crispy"

    protected MenuItem() {
    }

    public Long getId() { return id; }
    public Category getCategory() { return category; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public BigDecimal getPrice() { return price; }
    public boolean isVegetarian() { return vegetarian; }
    public boolean isAvailable() { return available; }
    public String getEmoji() { return emoji; }
    public String getImageUrl() { return imageUrl; }
    public String getDetails() { return details; }
    public String getTasteTags() { return tasteTags; }
}

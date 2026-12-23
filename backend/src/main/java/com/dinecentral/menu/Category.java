package com.dinecentral.menu;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Entity for the `categories` table. Read-only in Phase 1, so there are getters but no setters. */
@Entity
@Table(name = "categories")
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String slug;
    private String name;
    private String emoji;
    private int sortOrder; // Spring maps sortOrder -> sort_order column automatically

    protected Category() {
    }

    public Long getId() { return id; }
    public String getSlug() { return slug; }
    public String getName() { return name; }
    public String getEmoji() { return emoji; }
    public int getSortOrder() { return sortOrder; }
}

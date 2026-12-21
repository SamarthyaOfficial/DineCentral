package com.dinecentral.hello;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * ENTITY: a Java class that mirrors one database table (here: `greetings`).
 * Hibernate (the JPA implementation) turns each row into an instance of this class.
 * This is an internal, database-shaped object. It never goes straight out over the API.
 */
@Entity
@Table(name = "greetings")
public class Greeting {

    @Id // primary key
    @GeneratedValue(strategy = GenerationType.IDENTITY) // the DB generates the id
    private Long id;

    @Column(nullable = false)
    private String message;

    // JPA needs a no-argument constructor so Hibernate can create instances itself.
    protected Greeting() {
    }

    public Greeting(String message) {
        this.message = message;
    }

    public Long getId() {
        return id;
    }

    public String getMessage() {
        return message;
    }
}

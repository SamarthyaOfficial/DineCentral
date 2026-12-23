package com.dinecentral.user;

/** The three kinds of users. Stored as text in the DB (EnumType.STRING), never as a number. */
public enum Role {
    CUSTOMER,
    STAFF,
    MANAGER
}

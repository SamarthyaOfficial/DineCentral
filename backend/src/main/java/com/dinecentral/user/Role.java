package com.dinecentral.user;

/** The four kinds of users: customers, kitchen cooks, counter staff and managers. Stored as text in the DB (EnumType.STRING), never as a number. */
public enum Role {
    CUSTOMER,
    KITCHEN,
    STAFF,
    MANAGER,
    RIDER
}

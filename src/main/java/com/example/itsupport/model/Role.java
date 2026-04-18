package com.example.itsupport.model;

/**
 * Roles available in the system.
 *
 * VIEWER     – read-only access to all records
 * CREATOR    – VIEWER permissions + create new records
 * SUPER_ADMIN – full CRUD on records + user management
 */
public enum Role {
    VIEWER,
    CREATOR,
    SUPER_ADMIN
}

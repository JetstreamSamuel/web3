package com.app.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "account")
public class Account {
    @Id
    private Long id;

    private String username;
    private String role;

    @Column(name = "password_hash")
    private String passwordHash;

    protected Account() {}

    public long id() { return id; }
    public String username() { return username; }
    public String role() { return role; }
    public String passwordHash() { return passwordHash; }
}
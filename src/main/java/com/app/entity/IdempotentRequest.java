package com.app.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "idempotent_request")
public class IdempotentRequest {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_id")
    private long accountId;

    @Column(name = "request_key")
    private String key;

    @Column(name = "request_hash")
    private String hash;

    @Column(name = "response_body")
    private String response;

    protected IdempotentRequest() {}

    public IdempotentRequest(long accountId, String key, String hash, String response) {
        this.accountId = accountId;
        this.key = key;
        this.hash = hash;
        this.response = response;
    }

    public String hash() { return hash; }

    public String response() { return response; }
}
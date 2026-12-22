package com.app.entity;

import com.app.model.Point;
import com.app.model.HistoryRow;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "check_result")
public class CheckResult {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_id")
    private long accountId;

    @Column(name = "version_id")
    private long versionId;

    private int x;
    private BigDecimal y;
    private BigDecimal radius;
    private boolean hit;

    @Column(name = "checked_at")
    private Instant checkedAt;

    protected CheckResult() {}

    public CheckResult(long accountId, long versionId, Point point, boolean hit) {
        this.accountId = accountId;
        this.versionId = versionId;
        x = point.x();
        y = point.y();
        radius = point.r();
        this.hit = hit;
        checkedAt = Instant.now();
    }

    public HistoryRow row() {
        return new HistoryRow(id, versionId, x, y, radius, hit, checkedAt);
    }
}
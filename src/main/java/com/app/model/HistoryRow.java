package com.app.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

public record HistoryRow(long id, long versionId, int x, BigDecimal y, BigDecimal r, boolean hit, Instant checkedAt)
        implements Serializable {
    private static final DateTimeFormatter TIME = DateTimeFormatter
            .ofPattern("dd.MM.yyyy HH:mm:ss")
            .withZone(ZoneOffset.UTC);

    public String result() {
        return hit ? "Попадание" : "Промах";
    }

    public String time() {
        return TIME.format(checkedAt);
    }
}
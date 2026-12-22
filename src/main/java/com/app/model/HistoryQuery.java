package com.app.model;

import java.io.Serializable;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

public record HistoryQuery(Long versionId, Boolean hit, Instant from, Instant until, Sort sort)
        implements Serializable {
    public static final HistoryQuery DEFAULT = new HistoryQuery(null, null, null, null, Sort.NEWEST);

    public HistoryQuery {
        if (versionId != null && versionId < 1) throw new IllegalArgumentException("Неверная версия.");
        if (from != null && until != null && !from.isBefore(until)) {
            throw new IllegalArgumentException("Начало периода должно быть раньше конца.");
        }
    }

    public static Instant utc(String value) {
        if (value == null || value.isBlank()) return null;
        return LocalDateTime.parse(value).toInstant(ZoneOffset.UTC);
    }

    public enum Sort { NEWEST, OLDEST, VERSION, RESULT }
}
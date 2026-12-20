package com.app.model;

import java.io.Serializable;
import java.time.Instant;

public record PublishedArea(long id, double shiftX, double shiftY, double angle, Instant publishedAt)
        implements Serializable {
    @Override public String toString() { return "Версия №" + id; }
}
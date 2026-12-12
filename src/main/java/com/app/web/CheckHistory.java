package com.app.web;

import com.app.model.Point;
import jakarta.enterprise.context.SessionScoped;
import jakarta.inject.Named;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Named("checkHistory")
@SessionScoped
public class CheckHistory implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final int LIMIT = 50;
    private static final DateTimeFormatter TIME = DateTimeFormatter
            .ofPattern("dd.MM.yyyy HH:mm:ss")
            .withZone(ZoneOffset.UTC);

    private final List<Row> rows = new ArrayList<>();

    public synchronized void add(Point point, boolean hit) {
        rows.addFirst(new Row(point.x(), point.y(), point.r(), hit, Instant.now()));
        if (rows.size() > LIMIT) {
            rows.removeLast();
        }
    }

    public synchronized List<Row> getRows() {
        return List.copyOf(rows);
    }

    public record Row(int x, BigDecimal y, BigDecimal r, boolean hit, Instant checkedAt)
            implements Serializable {
        public String result() {
            return hit ? "Попадание" : "Промах";
        }

        public String time() {
            return TIME.format(checkedAt);
        }
    }
}

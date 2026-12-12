package com.app.web;

import com.app.model.HistoryRow;
import com.app.model.Point;

import jakarta.enterprise.context.SessionScoped;
import jakarta.inject.Named;

import java.io.Serializable;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Named("checkHistory")
@SessionScoped
public class CheckHistory implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final int LIMIT = 50;

    private final List<HistoryRow> rows = new ArrayList<>();

    public synchronized void add(Point point, boolean hit) {
        rows.addFirst(new HistoryRow(point.x(), point.y(), point.r(), hit, Instant.now()));
        if (rows.size() > LIMIT) {
            rows.removeLast();
        }
    }

    public synchronized List<HistoryRow> getRows() {
        return List.copyOf(rows);
    }
}
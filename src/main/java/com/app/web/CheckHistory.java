package com.app.web;

import com.app.auth.SessionAccount;
import com.app.model.HistoryRow;
import com.app.model.Point;
import com.app.service.HistoryService;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import java.util.List;

@Named("checkHistory")
@RequestScoped
public class CheckHistory {
    @Inject
    private HistoryService history;

    @Inject
    private SessionAccount account;

    private List<HistoryRow> rows;

    public boolean checkAndSave(Point point) {
        boolean hit = history.checkAndSave(account.requireId(), point);
        rows = null;
        return hit;
    }

    public List<HistoryRow> getRows() {
        if (rows == null) {
            rows = history.findRecent(account.requireId());
        }
        return rows;
    }
}
package com.app.api;

import com.app.auth.SessionAccount;
import com.app.model.HistoryQuery;
import com.app.service.HistoryService;
import jakarta.inject.Inject;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.DateTimeException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class HistoryExportServlet extends HttpServlet {
    private static final Logger LOG = Logger.getLogger(HistoryExportServlet.class.getName());

    @Inject private SessionAccount account;
    @Inject private HistoryService history;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HistoryQuery filter;
        try {
            String version = request.getParameter("version");
            String sort = request.getParameter("sort");
            String result = request.getParameter("result");
            Boolean hit = switch (result == null ? "" : result) {
                case "" -> null;
                case "true" -> true;
                case "false" -> false;
                default -> throw new IllegalArgumentException();
            };
            filter = new HistoryQuery(version == null || version.isEmpty() ? null : Long.valueOf(version),
                    hit, HistoryQuery.utc(request.getParameter("from")),
                    HistoryQuery.utc(request.getParameter("until")),
                    sort == null ? HistoryQuery.Sort.NEWEST : HistoryQuery.Sort.valueOf(sort));
        } catch (IllegalArgumentException | DateTimeException e) {
            ApiResponse.error(response, 400, "Неверные параметры фильтра.");
            return;
        }

        response.setContentType("text/csv; charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=\"point-history.csv\"");
        try {
            history.writeCsv(account.requireId(), filter,
                    new OutputStreamWriter(response.getOutputStream(), StandardCharsets.UTF_8));
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Не удалось выгрузить историю", e);
            if (!response.isCommitted()) {
                response.reset();
                response.setHeader("Cache-Control", "no-store");
                ApiResponse.error(response, 500, "Не удалось выгрузить историю.");
                return;
            }
            throw new IOException("CSV export interrupted", e);
        }
    }
}
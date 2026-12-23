package com.app.web;

import com.app.auth.SessionAccount;
import com.app.model.HistoryQuery;
import com.app.model.HistoryRow;
import com.app.service.AreaService;
import com.app.service.HistoryService;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import java.io.Serializable;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.DateTimeException;
import java.util.List;

@Named
@ViewScoped
public class CheckHistory implements Serializable {
    private static final String PAGE_CACHE = CheckHistory.class.getName() + ".page";

    @Inject private HistoryService history;
    @Inject private AreaService areas;
    @Inject private SessionAccount account;

    private HistoryQuery filter = HistoryQuery.DEFAULT;
    private Long version;
    private String result;
    private String from;
    private String until;
    private HistoryQuery.Sort sort = HistoryQuery.Sort.NEWEST;
    private int page;

    public void apply() {
        try {
            filter = new HistoryQuery(version, result == null || result.isEmpty() ? null : Boolean.valueOf(result),
                    HistoryQuery.utc(from), HistoryQuery.utc(until), sort);
            page = 0;
            reload();
        } catch (IllegalArgumentException | DateTimeException e) {
            FacesContext.getCurrentInstance().addMessage("historyForm:filters",
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Проверьте указанный период (UTC).", null));
        }
    }

    public void previous() {
        page = Math.max(0, current().page() - 1);
        reload();
    }

    public void next() {
        page = Math.min(current().lastPage(), current().page() + 1);
        reload();
    }

    public void clear() {
        history.clear(account.requireId());
        page = 0;
        reload();
    }

    public void reload() {
        FacesContext.getCurrentInstance().getExternalContext().getRequestMap().remove(PAGE_CACHE);
    }

    private HistoryService.Page current() {
        var request = FacesContext.getCurrentInstance().getExternalContext().getRequestMap();
        return (HistoryService.Page) request.computeIfAbsent(PAGE_CACHE,
                key -> history.findPage(account.requireId(), filter, page));
    }

    public List<HistoryRow> getRows() { return current().rows(); }
    public int getPageNumber() { return current().page() + 1; }
    public int getPageCount() { return current().lastPage() + 1; }
    public long getTotal() { return current().total(); }
    public boolean isHasPrevious() { return current().page() > 0; }
    public boolean isHasNext() { return current().page() < current().lastPage(); }

    public String getExportUrl() {
        var url = new StringBuilder(FacesContext.getCurrentInstance().getExternalContext().getRequestContextPath())
                .append("/api/history.csv?sort=").append(filter.sort());
        if (filter.versionId() != null) url.append("&version=").append(filter.versionId());
        if (filter.hit() != null) url.append("&result=").append(filter.hit());
        if (filter.from() != null) url.append("&from=").append(encode(filter.from().toString().replace("Z", "")));
        if (filter.until() != null) url.append("&until=").append(encode(filter.until().toString().replace("Z", "")));
        return url.toString();
    }

    private String encode(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }

    @SuppressWarnings("unchecked")
    public List<Long> getVersions() {
        return (List<Long>) FacesContext.getCurrentInstance().getExternalContext().getRequestMap()
                .computeIfAbsent(CheckHistory.class.getName() + ".versions", key -> areas.versionIds());
    }

    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
    public String getResult() { return result; }
    public void setResult(String result) { this.result = result; }
    public String getFrom() { return from; }
    public void setFrom(String from) { this.from = from; }
    public String getUntil() { return until; }
    public void setUntil(String until) { this.until = until; }
    public HistoryQuery.Sort getSort() { return sort; }
    public void setSort(HistoryQuery.Sort sort) { this.sort = sort; }
}
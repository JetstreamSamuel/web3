package com.app.web;

import com.app.auth.SessionAccount;
import com.app.model.Point;
import com.app.model.PublishedArea;
import com.app.service.AreaService;
import com.app.service.CheckService;
import com.app.service.HistoryService;

import jakarta.faces.view.ViewScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.component.UIComponent;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.validation.ConstraintViolationException;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

@Named("form")
@ViewScoped
public class Form implements Serializable {
    private static final List<Integer> X_OPTIONS = List.of(-5, -4, -3, -2, -1, 0, 1, 2, 3);

    @Inject private CheckHistory history;
    @Inject private AreaService areas;
    @Inject private HistoryService queries;
    @Inject private CheckService checks;
    @Inject private SessionAccount account;

    private Long resultId;
    private Long previewVersion;
    private PublishedArea area;

    public void open() {
        if (area != null) return;
        if (resultId != null) {
            var row = queries.findOwned(account.requireId(), resultId);
            if (row == null) {
                var ctx = FacesContext.getCurrentInstance();
                ctx.getExternalContext().setResponseStatus(404);
                ctx.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, "Проверка не найдена.", null));
            } else {
                area = areas.find(row.versionId());
                x = row.x();
                y = row.y();
                r = row.r();
                result = row.result();
            }
        } else if (previewVersion != null) {
            try {
                area = areas.find(previewVersion);
            } catch (IllegalArgumentException e) {
                var ctx = FacesContext.getCurrentInstance();
                ctx.getExternalContext().setResponseStatus(404);
                ctx.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, "Версия области не найдена.", null));
            }
        }
        if (area == null) area = areas.find(null);
    }

    public Long getPreviewVersion() { return previewVersion; }
    public void setPreviewVersion(Long previewVersion) { this.previewVersion = previewVersion; }

    public long getVersionId() { return area.id(); }
    public double getShiftX() { return area.shiftX(); }
    public double getShiftY() { return area.shiftY(); }
    public double getAngle() { return area.angle(); }
    public Long getResultId() { return resultId; }
    public void setResultId(Long resultId) { this.resultId = resultId; }

    private Integer x;
    private BigDecimal y;
    private BigDecimal r;
    private String result;

    public String check() {
        result = null;
        try {
            Point point = new Point(x, y, r);
            result = checks.check(account.requireId(), area.id(), point).result();
            history.reload();
        } catch (ConstraintViolationException e) {
            for (var violation : e.getConstraintViolations()) {
                String field = violation.getPropertyPath().toString();
                String message = switch (field) {
                    case "x" -> "Выберите X от -5 до 3.";
                    case "y" -> "Y должен быть строго между -3 и 5.";
                    case "r" -> "R должен быть строго между 1 и 4.";
                    default -> "Проверьте координаты точки.";
                };
                showError(field, message);
            }
        } catch (IllegalArgumentException e) {
            showError("", e.getMessage());
        }
        return null;
    }

    private void showError(String field, String message) {
        FacesContext context = FacesContext.getCurrentInstance();
        UIComponent input = switch (field) {
            case "x" -> context.getViewRoot().findComponent("pointForm:x");
            case "y" -> context.getViewRoot().findComponent("pointForm:y:input");
            case "r" -> context.getViewRoot().findComponent("pointForm:r");
            default -> null;
        };
        context.validationFailed();
        context.addMessage(input == null ? null : input.getClientId(context),
                new FacesMessage(FacesMessage.SEVERITY_ERROR, message, null));
    }

    public List<Integer> getAllowedXValues() {
        return X_OPTIONS;
    }

    public Integer getX() {
        return x;
    }

    public void setX(Integer x) {
        this.x = x;
    }

    public BigDecimal getY() {
        return y;
    }

    public void setY(BigDecimal y) {
        this.y = y;
    }

    public BigDecimal getR() {
        return r;
    }

    public void setR(BigDecimal r) {
        this.r = r;
    }

    public String getResult() {
        return result;
    }
}
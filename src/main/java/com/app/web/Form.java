package com.app.web;

import com.app.model.Point;
import com.app.service.PointCheckService;
import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.component.UIComponent;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.validation.ConstraintViolationException;

import java.math.BigDecimal;
import java.util.List;

@Named("form")
@RequestScoped
public class Form {
    private static final List<Integer> X_OPTIONS = List.of(-5, -4, -3, -2, -1, 0, 1, 2, 3);

    @Inject
    PointCheckService pointChecks;

    @Inject
    CheckHistory history;

    private Integer x;
    private BigDecimal y;
    private BigDecimal r;
    private String result;

    public String check() {
        try {
            Point point = new Point(x, y, r);
            boolean hit = pointChecks.check(point, 0, 0, 0);
            history.add(point, hit);
            result = hit ? "Попадание" : "Промах";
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
package com.app.web;

import com.app.auth.SessionAccount;
import com.app.model.AreaSettings;
import com.app.service.AreaService;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.persistence.OptimisticLockException;
import jakarta.validation.ConstraintViolationException;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

@Named
@ViewScoped
public class AreaAdmin implements Serializable {
    @Inject private AreaService areas;
    @Inject private SessionAccount account;

    private List<Long> versions = List.of();
    private List<Long> deletableVersions = List.of();
    private Long versionToDelete;
    private long revision;
    private BigDecimal shiftX;
    private BigDecimal shiftY;
    private BigDecimal angle;

    public void reload() {
        requireAdmin();
        load(areas.draft());
        reloadVersions();
    }

    private void reloadVersions() {
        versions = List.copyOf(areas.versionIds());
        deletableVersions = List.copyOf(areas.deletableVersionIds());
        versionToDelete = null;
    }

    public void deleteVersion() {
        requireAdmin();
        if (versionToDelete == null) {
            message(FacesMessage.SEVERITY_ERROR, "Выберите версию для удаления.");
            return;
        }
        long id = versionToDelete;
        try {
            areas.delete(id);
            message(FacesMessage.SEVERITY_INFO, "Версия №" + id + " удалена.");
        } catch (IllegalArgumentException e) {
            message(FacesMessage.SEVERITY_ERROR, e.getMessage());
        }
        reloadVersions();
    }

    public void save() { change(false); }
    public void publish() { change(true); }

    private void change(boolean publish) {
        requireAdmin();
        try {
            String submitted = FacesContext.getCurrentInstance().getExternalContext()
                    .getRequestParameterMap().get("draftRevision");
            if (submitted == null || !submitted.matches("[0-9]{1,19}")) {
                throw new IllegalArgumentException("Некорректная ревизия черновика.");
            }
            var draft = areas.change(Long.parseLong(submitted), new AreaSettings(shiftX.doubleValue(), shiftY.doubleValue(),
                    angle.doubleValue()), publish);
            load(draft);
            if (publish) reloadVersions();
            message(FacesMessage.SEVERITY_INFO, publish
                    ? "Опубликована версия №" + draft.published() + "." : "Черновик сохранён.");
        } catch (RuntimeException e) {
            if (causedBy(e, OptimisticLockException.class)) {
                message(FacesMessage.SEVERITY_ERROR,
                        "Черновик изменился в другой вкладке. Ваш ввод не сохранён. Обновите черновик перед повтором.");
            } else if (e instanceof ConstraintViolationException || e instanceof IllegalArgumentException) {
                message(FacesMessage.SEVERITY_ERROR, "Смещение: от −1000 до 1000, угол: от −360° до 360°.");
            } else {
                throw e;
            }
        }
    }

    private void requireAdmin() {
        if (!account.isAdmin()) throw new SecurityException("Требуются права администратора");
    }

    private static boolean causedBy(Throwable error, Class<? extends Throwable> type) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (type.isInstance(cause)) return true;
        }
        return false;
    }

    private void load(AreaService.Draft draft) {
        revision = draft.revision();
        shiftX = BigDecimal.valueOf(draft.settings().shiftX());
        shiftY = BigDecimal.valueOf(draft.settings().shiftY());
        angle = BigDecimal.valueOf(draft.settings().angle());
    }

    private void message(FacesMessage.Severity severity, String text) {
        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(severity, text, null));
    }

    public List<Long> getVersions() { return versions; }
    public List<Long> getDeletableVersions() { return deletableVersions; }
    public Long getVersionToDelete() { return versionToDelete; }
    public void setVersionToDelete(Long versionToDelete) { this.versionToDelete = versionToDelete; }

    public long getRevision() { return revision; }
    public BigDecimal getShiftX() { return shiftX; }
    public void setShiftX(BigDecimal shiftX) { this.shiftX = shiftX; }
    public BigDecimal getShiftY() { return shiftY; }
    public void setShiftY(BigDecimal shiftY) { this.shiftY = shiftY; }
    public BigDecimal getAngle() { return angle; }
    public void setAngle(BigDecimal angle) { this.angle = angle; }
}
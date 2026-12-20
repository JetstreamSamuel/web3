package com.app.auth;

import jakarta.enterprise.context.SessionScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpServletRequest;

import java.io.Serializable;
import java.util.UUID;

@Named
@SessionScoped
public class SessionAccount implements Serializable {
    public static final String IDENTITY_ATTRIBUTE = SessionAccount.class.getName() + ".identity";
    @Inject Accounts accounts;
    private volatile Accounts.Identity identity;
    private volatile String csrf = UUID.randomUUID().toString();

    public String login(String username, String password) {
        var context = FacesContext.getCurrentInstance();
        if (identity != null) return "/index.xhtml?faces-redirect=true";
        var found = accounts.login(username, password);
        if (found == null) {
            context.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR,
                    "Неверный логин или пароль.", null));
            return null;
        }
        var request = (HttpServletRequest) context.getExternalContext().getRequest();
        request.changeSessionId();
        csrf = UUID.randomUUID().toString();
        request.getSession().setAttribute(IDENTITY_ATTRIBUTE, found);
        identity = found;
        return "/index.xhtml?faces-redirect=true";
    }

    public String logout() {
        FacesContext.getCurrentInstance().getExternalContext().invalidateSession();
        return "/login.xhtml?faces-redirect=true";
    }

    public boolean isLoggedIn() { return identity != null; }

    public boolean isAdmin() {
        var user = identity;
        return user != null && "ADMIN".equals(user.role());
    }
    public String getCsrf() { return csrf; }

    public String getUsername() {
        var user = identity;
        return user == null ? "" : user.username();
    }

    public long requireId() {
        var user = identity;
        if (user == null) throw new IllegalStateException("Требуется вход");
        return user.id();
    }
}
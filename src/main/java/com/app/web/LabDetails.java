package com.app.web;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Named;

@Named
@ApplicationScoped
public class LabDetails {
    public String getStudent() { return setting("POINT_STUDENT", "Беляев Ярослав Игоревич"); }

    public String getGroup() { return setting("POINT_GROUP", "P3212"); }

    public String getVariant() { return setting("POINT_VARIANT", "987521"); }

    private static String setting(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}
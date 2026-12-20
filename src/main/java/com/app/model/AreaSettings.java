package com.app.model;

import jakarta.validation.constraints.AssertTrue;

import java.io.Serializable;

public record AreaSettings(double shiftX, double shiftY, double angle) implements Serializable {
    @AssertTrue
    public boolean isInRange() {
        return Math.abs(shiftX) <= 1000 && Math.abs(shiftY) <= 1000 && Math.abs(angle) <= 360;
    }
}
package com.app.service;

import com.app.model.Point;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;

@ApplicationScoped
public class PointCheckService {
    @Inject
    Validator validator;

    public boolean check(Point point, double shiftX, double shiftY, double angle) {
        if (point == null) {
            throw new IllegalArgumentException("Точка не передана");
        }

        var violations = validator.validate(point);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }

        double y = point.y().doubleValue();
        double r = point.r().doubleValue();
        if (!(y > -3 && y < 5 && r > 1 && r < 4)) {
            throw new IllegalArgumentException("Число слишком близко к границе диапазона");
        }

        return Geometry.hit(point.x(), y, r, shiftX, shiftY, angle);
    }
}

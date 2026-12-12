package com.app.service;

public final class Geometry {
    private Geometry() {}

    public static boolean hit(double x, double y, double r, double shiftX, double shiftY, double angle) {
        double radians = Math.toRadians(angle);
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);

        double dx = x - shiftX;
        double dy = y - shiftY;

        double u = dx * cos + dy * sin;
        double v = -dx * sin + dy * cos;

        double eps = 1e-10 * Math.max(1.0, r);

        boolean triangle = u >= -r - eps && u <= eps
                && v >= -eps && v <= u + r + eps;
        boolean rectangle = u >= -eps && u <= r + eps
                && v >= -eps && v <= r / 2 + eps;
        boolean quarter = u >= -eps && v <= eps
                && Math.hypot(u, v) <= r + eps;

        return triangle || rectangle || quarter;
    }
}

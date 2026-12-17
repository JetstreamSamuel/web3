package com.app.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "area_version")
public class AreaVersion {
    @Id
    private Long id;

    @Column(name = "shift_x")
    private double shiftX;

    @Column(name = "shift_y")
    private double shiftY;

    private double angle;

    protected AreaVersion() {}

    public Long getId() { return id; }
    public double getShiftX() { return shiftX; }
    public double getShiftY() { return shiftY; }
    public double getAngle() { return angle; }
}
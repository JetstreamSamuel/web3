package com.app.entity;

import com.app.model.AreaSettings;
import com.app.model.PublishedArea;
import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import java.time.Instant;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "area_version")
public class AreaVersion {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "shift_x")
    private double shiftX;

    @Column(name = "shift_y")
    private double shiftY;

    private double angle;

    @Column(name = "published_at")
    private Instant publishedAt;

    protected AreaVersion() {}

    public AreaVersion(AreaSettings settings) {
        shiftX = settings.shiftX();
        shiftY = settings.shiftY();
        angle = settings.angle();
        publishedAt = Instant.now();
    }

    public PublishedArea snapshot() {
        return new PublishedArea(id, shiftX, shiftY, angle, publishedAt);
    }
}
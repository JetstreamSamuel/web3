package com.app.entity;

import com.app.model.AreaSettings;
import jakarta.persistence.*;

@Entity
@Table(name = "area_draft")
public class AreaDraft {
    @Id
    private Long id;

    @Version
    private long revision;

    @Column(name = "shift_x")
    private double shiftX;

    @Column(name = "shift_y")
    private double shiftY;
    private double angle;
    private long publications;

    protected AreaDraft() {}

    public long revision() { return revision; }

    public AreaSettings settings() { return new AreaSettings(shiftX, shiftY, angle); }

    public void edit(AreaSettings settings, boolean publish) {
        shiftX = settings.shiftX();
        shiftY = settings.shiftY();
        angle = settings.angle();
        if (publish) publications++;
    }
}
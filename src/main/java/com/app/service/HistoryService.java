package com.app.service;

import com.app.entity.AreaVersion;
import com.app.entity.CheckResult;
import com.app.model.HistoryRow;
import com.app.model.Point;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;

import java.util.List;

@ApplicationScoped
public class HistoryService {
    private static final int LIMIT = 50;

    @PersistenceContext(unitName = "pointCheck")
    private EntityManager em;

    @Inject
    private PointCheckService pointChecks;

    @Transactional
    public boolean checkAndSave(long userId, Point point) {
        var version = em.createQuery("select v from AreaVersion v order by v.id desc", AreaVersion.class)
                .setMaxResults(1)
                .getSingleResult();
        boolean hit = pointChecks.check(point, version.getShiftX(), version.getShiftY(), version.getAngle());
        em.persist(new CheckResult(userId, version.getId(), point, hit));
        return hit;
    }

    @Transactional
    public List<HistoryRow> findRecent(long userId) {
        return em.createQuery("""
                select new com.app.model.HistoryRow(r.x, r.y, r.radius, r.hit, r.checkedAt)
                from CheckResult r where r.accountId = :owner
                order by r.checkedAt desc, r.id desc
                """, HistoryRow.class)
                .setParameter("owner", userId)
                .setMaxResults(LIMIT)
                .getResultList();
    }
}
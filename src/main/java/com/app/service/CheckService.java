package com.app.service;

import com.app.entity.Account;
import com.app.entity.CheckResult;
import com.app.entity.IdempotentRequest;
import com.app.model.HistoryRow;
import com.app.model.Point;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.json.Json;
import jakarta.json.JsonObject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;

import java.util.ArrayList;
import java.util.List;

@ApplicationScoped
public class CheckService {
    @PersistenceContext(unitName = "pointCheck")
    private EntityManager em;

    @Inject private AreaService areas;
    @Inject private PointCheckService pointChecks;
    @Inject private Event<HistoryChanged> changes;

    @Transactional
    public HistoryRow check(long accountId, long versionId, Point point) {
        return save(accountId, versionId, List.of(point)).getFirst();
    }

    @Transactional
    public ApiResult checkBatch(long accountId, Long versionId, List<Point> points, String key, String hash) {
        if (key != null) {
            // Все запросы этого пользователя с ключом сериализуются до фиксации транзакции.
            if (em.find(Account.class, accountId, LockModeType.PESSIMISTIC_WRITE) == null) {
                throw new IllegalStateException("Нет учётной записи");
            }
            var previous = em.createQuery("""
                    select i from IdempotentRequest i where i.accountId = :owner and i.key = :key
                    """, IdempotentRequest.class)
                    .setParameter("owner", accountId).setParameter("key", key)
                    .getResultList();
            if (!previous.isEmpty()) {
                var old = previous.getFirst();
                if (!old.hash().equals(hash)) throw new IdempotencyConflict();
                return new ApiResult(old.response(), true);
            }
        }

        var rows = save(accountId, versionId, points);
        var results = Json.createArrayBuilder();
        rows.forEach(row -> results.add(json(row)));
        String body = Json.createObjectBuilder().add("results", results).build().toString();
        if (key != null) em.persist(new IdempotentRequest(accountId, key, hash, body));
        return new ApiResult(body, false);
    }

    private List<HistoryRow> save(long accountId, Long versionId, List<Point> points) {
        if (points.isEmpty() || points.size() > 500) {
            throw new IllegalArgumentException("Нужно от 1 до 500 точек.");
        }
        var area = areas.findForCheck(versionId);
        var checked = new ArrayList<CheckResult>(points.size());
        for (int i = 0; i < points.size(); i++) {
            var point = points.get(i);
            final boolean hit;
            try {
                hit = pointChecks.check(point, area.shiftX(), area.shiftY(), area.angle());
            } catch (jakarta.validation.ConstraintViolationException e) {
                String fields = e.getConstraintViolations().stream()
                        .map(v -> v.getPropertyPath() + ": " + v.getMessage()).sorted()
                        .collect(java.util.stream.Collectors.joining("; "));
                throw new IllegalArgumentException("Точка " + (i + 1) + ": " + fields, e);
            }
            checked.add(new CheckResult(accountId, area.id(), point, hit));
        }
        checked.forEach(em::persist);
        em.flush();
        changes.fire(new HistoryChanged(accountId));
        return checked.stream().map(CheckResult::row).toList();
    }

    private static JsonObject json(HistoryRow row) {
        return Json.createObjectBuilder()
                .add("id", row.id()).add("versionId", row.versionId())
                .add("x", row.x()).add("y", row.y()).add("r", row.r())
                .add("hit", row.hit()).add("checkedAt", row.checkedAt().toString()).build();
    }

    public record ApiResult(String body, boolean replayed) {}
}
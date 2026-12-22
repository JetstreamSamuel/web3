package com.app.service;

import com.app.model.HistoryQuery;
import com.app.model.HistoryRow;
import com.app.model.Point;
import jakarta.annotation.Resource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.transaction.Transactional;

import javax.sql.DataSource;
import java.io.IOException;
import java.io.Writer;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

@ApplicationScoped
public class HistoryService {
    public static final int PAGE_SIZE = 10;
    private static final String ROW = "new app.model.HistoryRow(r.id, r.versionId, r.x, r.y, r.radius, r.hit, r.checkedAt)";

    @PersistenceContext(unitName = "pointCheck")
    private EntityManager em;

    @Inject private AreaService areas;
    @Inject private CheckService checks;

    @Resource(lookup = "java:jboss/datasources/lab3")
    private DataSource source;

    // Старый интерфейс формы используется до обновления Facelets.
    public boolean checkAndSave(long owner, Point point) {
        return checks.check(owner, areas.find(null).id(), point).hit();
    }

    @Transactional
    public List<HistoryRow> findRecent(long owner) {
        return em.createQuery("select " + ROW + " from CheckResult r where r.accountId = :owner"
                        + " order by r.checkedAt desc, r.id desc", HistoryRow.class)
                .setParameter("owner", owner).setMaxResults(50).getResultList();
    }

    @Transactional
    public HistoryRow findOwned(long owner, long resultId) {
        return em.createQuery("select " + ROW + " from CheckResult r where r.accountId = :owner and r.id = :id",
                        HistoryRow.class)
                .setParameter("owner", owner).setParameter("id", resultId)
                .getResultList().stream().findFirst().orElse(null);
    }

    @Transactional
    public Page findPage(long owner, HistoryQuery filter, int requestedPage) {
        String where = """
                 from CheckResult r where r.accountId = :owner
                """;
        if (filter.versionId() != null) where += " and r.versionId = :version";
        if (filter.hit() != null) where += " and r.hit = :hit";
        if (filter.from() != null) where += " and r.checkedAt >= :from";
        if (filter.until() != null) where += " and r.checkedAt < :until";

        long total = bind(em.createQuery("select count(r)" + where, Long.class), owner, filter)
                .getSingleResult();
        int lastPage = (int) Math.min(Integer.MAX_VALUE / PAGE_SIZE, Math.max(0, (total - 1) / PAGE_SIZE));
        int page = Math.clamp(requestedPage, 0, lastPage);

        String order = switch (filter.sort()) {
            case NEWEST -> "r.checkedAt desc, r.id desc";
            case OLDEST -> "r.checkedAt asc, r.id asc";
            case VERSION -> "r.versionId desc, r.checkedAt desc, r.id desc";
            case RESULT -> "r.hit desc, r.checkedAt desc, r.id desc";
        };
        var rows = bind(em.createQuery("select " + ROW + where + " order by " + order, HistoryRow.class),
                owner, filter)
                .setFirstResult(page * PAGE_SIZE).setMaxResults(PAGE_SIZE).getResultList();
        return new Page(rows, page, lastPage, total);
    }

    private <T> TypedQuery<T> bind(TypedQuery<T> query, long owner, HistoryQuery filter) {
        query.setParameter("owner", owner);
        if (filter.versionId() != null) query.setParameter("version", filter.versionId());
        if (filter.hit() != null) query.setParameter("hit", filter.hit());
        if (filter.from() != null) query.setParameter("from", filter.from());
        if (filter.until() != null) query.setParameter("until", filter.until());
        return query;
    }

    @Transactional(Transactional.TxType.NOT_SUPPORTED)
    public void writeCsv(long owner, HistoryQuery filter, Writer writer) throws IOException, SQLException {
        StringBuilder sql = new StringBuilder("""
                select id, version_id, x, y, radius, hit, checked_at
                from check_result where account_id = ?
                """);
        var parameters = new ArrayList<>();
        parameters.add(owner);
        if (filter.versionId() != null) {
            sql.append(" and version_id = ?");
            parameters.add(filter.versionId());
        }
        if (filter.hit() != null) {
            sql.append(" and hit = ?");
            parameters.add(filter.hit());
        }
        if (filter.from() != null) {
            sql.append(" and checked_at >= ?");
            parameters.add(filter.from().atOffset(ZoneOffset.UTC));
        }
        if (filter.until() != null) {
            sql.append(" and checked_at < ?");
            parameters.add(filter.until().atOffset(ZoneOffset.UTC));
        }
        sql.append(" order by ").append(switch (filter.sort()) {
            case NEWEST -> "checked_at desc, id desc";
            case OLDEST -> "checked_at asc, id asc";
            case VERSION -> "version_id desc, checked_at desc, id desc";
            case RESULT -> "hit desc, checked_at desc, id desc";
        });
        try (var connection = source.getConnection()) {
            connection.setAutoCommit(false);
            try (var statement = connection.prepareStatement(sql.toString())) {
                // PostgreSQL отдаёт строки курсором при выключенном autocommit.
                statement.setFetchSize(100);
                for (int i = 0; i < parameters.size(); i++) {
                    statement.setObject(i + 1, parameters.get(i));
                }
                try (var rows = statement.executeQuery()) {
                    writer.write("id,version_id,x,y,r,hit,checked_at\r\n");
                    while (rows.next()) {
                        writer.write(rows.getLong(1) + "," + rows.getLong(2) + "," + rows.getInt(3)
                                + "," + rows.getBigDecimal(4).toPlainString()
                                + "," + rows.getBigDecimal(5).toPlainString() + "," + rows.getBoolean(6)
                                + "," + rows.getObject(7, OffsetDateTime.class).toInstant() + "\r\n");
                    }
                    writer.flush();
                }
            } finally {
                connection.rollback();
            }
        }
    }

    public record Page(List<HistoryRow> rows, int page, int lastPage, long total) {}
}
package com.app.service;

import com.app.entity.AreaDraft;
import com.app.entity.AreaVersion;
import com.app.model.AreaSettings;
import com.app.model.PublishedArea;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.OptimisticLockException;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;

import java.util.List;

@ApplicationScoped
public class AreaService {
    @PersistenceContext(unitName = "pointCheck")
    private EntityManager em;

    @Inject private Validator validator;

    @Transactional
    public PublishedArea find(Long versionId) {
        return findVersion(versionId, LockModeType.NONE).snapshot();
    }

    @Transactional
    public PublishedArea findForCheck(Long versionId) {
        // Удерживаем версию до завершения транзакции записи результата.
        return findVersion(versionId, LockModeType.PESSIMISTIC_READ).snapshot();
    }

    private AreaVersion findVersion(Long versionId, LockModeType lock) {
        if (versionId == null) {
            return em.createQuery("select v from AreaVersion v order by v.id desc", AreaVersion.class)
                    .setLockMode(lock).setMaxResults(1).getSingleResult();
        }
        AreaVersion area = em.find(AreaVersion.class, versionId, lock);
        if (area == null) throw new IllegalArgumentException("Версия области не найдена.");
        return area;
    }

    @Transactional
    public List<Long> versionIds() {
        return em.createQuery("select v.id from AreaVersion v order by v.id desc", Long.class)
                .getResultList();
    }

    @Transactional
    public List<Long> deletableVersionIds() {
        return em.createQuery("""
                select v.id from AreaVersion v
                where v.id < (select max(latest.id) from AreaVersion latest)
                  and not exists (select r.id from CheckResult r where r.versionId = v.id)
                order by v.id desc
                """, Long.class).getResultList();
    }

    @Transactional
    public void delete(long id) {
        var version = em.find(AreaVersion.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (version == null) throw new IllegalArgumentException("Версия уже удалена или не найдена.");

        long current = em.createQuery("select max(v.id) from AreaVersion v", Long.class).getSingleResult();
        if (id == current) throw new IllegalArgumentException("Текущую версию удалить нельзя.");

        boolean used = !em.createQuery("select r.id from CheckResult r where r.versionId = :id", Long.class)
                .setParameter("id", id).setMaxResults(1).getResultList().isEmpty();
        if (used) throw new IllegalArgumentException("Есть проверки, которые ссылаются на эту версию.");

        em.remove(version);
        em.flush();
    }

    @Transactional
    public Draft draft() {
        return snapshot(em.find(AreaDraft.class, 1L), null);
    }

    @Transactional
    public Draft change(long expectedRevision, AreaSettings settings, boolean publish) {
        if (!Double.isFinite(settings.shiftX()) || !Double.isFinite(settings.shiftY())
                || !Double.isFinite(settings.angle())) {
            throw new IllegalArgumentException("Смещение и угол должны быть конечными числами.");
        }
        var violations = validator.validate(settings);
        if (!violations.isEmpty()) throw new ConstraintViolationException(violations);

        var entity = em.find(AreaDraft.class, 1L);
        if (entity.revision() != expectedRevision) throw new OptimisticLockException();
        entity.edit(settings, publish);

        em.flush();
        Long published = null;
        if (publish) {
            var version = new AreaVersion(settings);
            em.persist(version);
            published = version.snapshot().id();
        }
        return snapshot(entity, published);
    }

    private Draft snapshot(AreaDraft draft, Long published) {
        return new Draft(draft.revision(), draft.settings(), published);
    }

    public record Draft(long revision, AreaSettings settings, Long published) {}
}
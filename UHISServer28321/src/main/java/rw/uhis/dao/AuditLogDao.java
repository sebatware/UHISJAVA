package rw.uhis.dao;

import java.util.List;
import org.hibernate.Session;
import org.hibernate.Transaction;
import rw.uhis.model.AuditLog;

/**
 *
 * @author hp
 */
public class AuditLogDao {

    public AuditLog createAuditLog(AuditLog auditLogObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            ss.persist(auditLogObj);
            tr.commit();
            return auditLogObj;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public AuditLog updateAuditLog(AuditLog auditLogObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            AuditLog updated = ss.merge(auditLogObj);
            tr.commit();
            return updated;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public AuditLog deleteAuditLog(AuditLog auditLogObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            ss.remove(ss.merge(auditLogObj));
            tr.commit();
            return auditLogObj;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public AuditLog searchById(int id) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.get(AuditLog.class, id);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<AuditLog> findAll() {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT al FROM AuditLog al ORDER BY al.timestamp DESC", AuditLog.class).list();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<AuditLog> findByUser(int userId) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT al FROM AuditLog al WHERE al.performedBy.id = :uid ORDER BY al.timestamp DESC", AuditLog.class)
                    .setParameter("uid", userId)
                    .list();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<AuditLog> findByEntityName(String entityName) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT al FROM AuditLog al WHERE al.entityName = :en ORDER BY al.timestamp DESC", AuditLog.class)
                    .setParameter("en", entityName)
                    .list();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}

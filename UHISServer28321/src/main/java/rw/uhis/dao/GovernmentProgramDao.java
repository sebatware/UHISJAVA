package rw.uhis.dao;

import java.util.List;
import org.hibernate.Session;
import org.hibernate.Transaction;
import rw.uhis.model.GovernmentProgram;
import rw.uhis.model.EStatus;
/**
 *
 * @author hp
 */
public class GovernmentProgramDao {

    public GovernmentProgram createGovernmentProgram(GovernmentProgram governmentProgramObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            ss.persist(governmentProgramObj);
            tr.commit();
            return governmentProgramObj;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public GovernmentProgram updateGovernmentProgram(GovernmentProgram governmentProgramObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            GovernmentProgram updated = ss.merge(governmentProgramObj);
            tr.commit();
            return updated;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public GovernmentProgram deleteGovernmentProgram(GovernmentProgram governmentProgramObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            ss.remove(ss.merge(governmentProgramObj));
            tr.commit();
            return governmentProgramObj;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public GovernmentProgram searchById(int id) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.get(GovernmentProgram.class, id);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<GovernmentProgram> findAll() {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT g FROM GovernmentProgram g ORDER BY g.name", GovernmentProgram.class).list();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public GovernmentProgram findByCode(String code) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT g FROM GovernmentProgram g WHERE g.code = :code", GovernmentProgram.class)
                    .setParameter("code", code)
                    .setMaxResults(1)
                    .uniqueResult();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<GovernmentProgram> findByStatus(EStatus status) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT g FROM GovernmentProgram g WHERE g.status = :status ORDER BY g.name", GovernmentProgram.class)
                    .setParameter("status", status)
                    .list();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}

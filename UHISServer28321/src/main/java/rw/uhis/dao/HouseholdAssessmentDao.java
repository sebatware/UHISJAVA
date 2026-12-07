package rw.uhis.dao;

import java.util.List;
import org.hibernate.Session;
import org.hibernate.Transaction;
import rw.uhis.model.HouseholdAssessment;

/**
 *
 * @author hp
 */
public class HouseholdAssessmentDao {

    public HouseholdAssessment createHouseholdAssessment(HouseholdAssessment householdAssessmentObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            ss.persist(householdAssessmentObj);
            tr.commit();
            return householdAssessmentObj;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public HouseholdAssessment updateHouseholdAssessment(HouseholdAssessment householdAssessmentObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            HouseholdAssessment updated = ss.merge(householdAssessmentObj);
            tr.commit();
            return updated;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public HouseholdAssessment deleteHouseholdAssessment(HouseholdAssessment householdAssessmentObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            ss.remove(ss.merge(householdAssessmentObj));
            tr.commit();
            return householdAssessmentObj;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public HouseholdAssessment searchById(int id) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.get(HouseholdAssessment.class, id);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<HouseholdAssessment> findAll() {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT ha FROM HouseholdAssessment ha ORDER BY ha.id DESC", HouseholdAssessment.class).list();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<HouseholdAssessment> findByHousehold(int householdId) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT ha FROM HouseholdAssessment ha WHERE ha.household.id = :hid ORDER BY ha.id DESC", HouseholdAssessment.class)
                    .setParameter("hid", householdId)
                    .list();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public HouseholdAssessment findLatestByHousehold(int householdId) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT ha FROM HouseholdAssessment ha WHERE ha.household.id = :hid ORDER BY ha.id DESC", HouseholdAssessment.class)
                    .setParameter("hid", householdId)
                    .setMaxResults(1)
                    .uniqueResult();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    // how many HouseholdAssessment rows point to this household; used before deleting a household
    // returns -1 on a database error, so the caller can never mistake an error for "none"
    public long countByHousehold(int householdId) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT COUNT(ha) FROM HouseholdAssessment ha WHERE ha.household.id = :hid", Long.class)
                    .setParameter("hid", householdId)
                    .uniqueResult();
        } catch (Exception e) {
            e.printStackTrace();
            return -1;
        }
    }
}

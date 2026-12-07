package rw.uhis.dao;

import java.util.List;
import org.hibernate.Session;
import org.hibernate.Transaction;
import rw.uhis.model.HouseholdProgram;

/**
 *
 * @author hp
 */
public class HouseholdProgramDao {

    public HouseholdProgram createHouseholdProgram(HouseholdProgram householdProgramObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            ss.persist(householdProgramObj);
            tr.commit();
            return householdProgramObj;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public HouseholdProgram updateHouseholdProgram(HouseholdProgram householdProgramObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            HouseholdProgram updated = ss.merge(householdProgramObj);
            tr.commit();
            return updated;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public HouseholdProgram deleteHouseholdProgram(HouseholdProgram householdProgramObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            ss.remove(ss.merge(householdProgramObj));
            tr.commit();
            return householdProgramObj;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public HouseholdProgram searchById(int id) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.get(HouseholdProgram.class, id);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<HouseholdProgram> findAll() {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT hp FROM HouseholdProgram hp ORDER BY hp.enrolledOn DESC", HouseholdProgram.class).list();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<HouseholdProgram> findByHousehold(int householdId) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT hp FROM HouseholdProgram hp WHERE hp.household.id = :hid ORDER BY hp.enrolledOn DESC", HouseholdProgram.class)
                    .setParameter("hid", householdId)
                    .list();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<HouseholdProgram> findByProgram(int programId) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT hp FROM HouseholdProgram hp WHERE hp.governmentProgram.id = :pid ORDER BY hp.enrolledOn DESC", HouseholdProgram.class)
                    .setParameter("pid", programId)
                    .list();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    // how many HouseholdProgram rows point to this household; used before deleting a household
    // returns -1 on a database error, so the caller can never mistake an error for "none"
    public long countByHousehold(int householdId) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT COUNT(hp) FROM HouseholdProgram hp WHERE hp.household.id = :hid", Long.class)
                    .setParameter("hid", householdId)
                    .uniqueResult();
        } catch (Exception e) {
            e.printStackTrace();
            return -1;
        }
    }
}

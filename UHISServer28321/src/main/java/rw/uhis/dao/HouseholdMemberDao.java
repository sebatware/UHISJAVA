package rw.uhis.dao;

import java.util.List;
import org.hibernate.Session;
import org.hibernate.Transaction;
import rw.uhis.model.HouseholdMember;

/**
 *
 * @author hp
 */
public class HouseholdMemberDao {

    public HouseholdMember createHouseholdMember(HouseholdMember householdMemberObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            ss.persist(householdMemberObj);
            tr.commit();
            return householdMemberObj;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public HouseholdMember updateHouseholdMember(HouseholdMember householdMemberObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            HouseholdMember updated = ss.merge(householdMemberObj);
            tr.commit();
            return updated;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public HouseholdMember deleteHouseholdMember(HouseholdMember householdMemberObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            ss.remove(ss.merge(householdMemberObj));
            tr.commit();
            return householdMemberObj;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public HouseholdMember searchById(int id) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.get(HouseholdMember.class, id);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<HouseholdMember> findAll() {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT m FROM HouseholdMember m ORDER BY m.fullname", HouseholdMember.class).list();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<HouseholdMember> findByHousehold(int householdId) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT m FROM HouseholdMember m WHERE m.household.id = :hid ORDER BY m.dob", HouseholdMember.class)
                    .setParameter("hid", householdId)
                    .list();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public HouseholdMember findByNid(String nid) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT m FROM HouseholdMember m WHERE m.nid = :nid", HouseholdMember.class)
                    .setParameter("nid", nid)
                    .setMaxResults(1)
                    .uniqueResult();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    // how many members a household has; used before deleting a household
    // returns -1 on a database error, so the caller can never mistake an error for "no members"
    public long countByHousehold(int householdId) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT COUNT(m) FROM HouseholdMember m WHERE m.household.id = :hid", Long.class)
                    .setParameter("hid", householdId)
                    .uniqueResult();
        } catch (Exception e) {
            e.printStackTrace();
            return -1;
        }
    }
}

package rw.uhis.dao;

import java.util.List;
import org.hibernate.Session;
import org.hibernate.Transaction;
import rw.uhis.model.HouseholdExpenses;

/**
 *
 * @author hp
 */
public class HouseholdExpensesDao {

    public HouseholdExpenses createHouseholdExpenses(HouseholdExpenses householdExpensesObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            ss.persist(householdExpensesObj);
            tr.commit();
            return householdExpensesObj;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public HouseholdExpenses updateHouseholdExpenses(HouseholdExpenses householdExpensesObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            HouseholdExpenses updated = ss.merge(householdExpensesObj);
            tr.commit();
            return updated;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public HouseholdExpenses deleteHouseholdExpenses(HouseholdExpenses householdExpensesObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            ss.remove(ss.merge(householdExpensesObj));
            tr.commit();
            return householdExpensesObj;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public HouseholdExpenses searchById(int id) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.get(HouseholdExpenses.class, id);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<HouseholdExpenses> findAll() {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT x FROM HouseholdExpenses x ORDER BY x.month DESC", HouseholdExpenses.class).list();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<HouseholdExpenses> findByHousehold(int householdId) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT x FROM HouseholdExpenses x WHERE x.household.id = :hid ORDER BY x.month DESC, x.category", HouseholdExpenses.class)
                    .setParameter("hid", householdId)
                    .list();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    // how many HouseholdExpenses rows point to this household; used before deleting a household
    // returns -1 on a database error, so the caller can never mistake an error for "none"
    public long countByHousehold(int householdId) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT COUNT(x) FROM HouseholdExpenses x WHERE x.household.id = :hid", Long.class)
                    .setParameter("hid", householdId)
                    .uniqueResult();
        } catch (Exception e) {
            e.printStackTrace();
            return -1;
        }
    }
}

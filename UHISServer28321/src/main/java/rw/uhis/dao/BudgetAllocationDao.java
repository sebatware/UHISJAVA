package rw.uhis.dao;

import java.util.List;
import org.hibernate.Session;
import org.hibernate.Transaction;
import rw.uhis.model.BudgetAllocation;

/**
 *
 * @author hp
 */
public class BudgetAllocationDao {

    public BudgetAllocation createBudgetAllocation(BudgetAllocation budgetAllocationObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            ss.persist(budgetAllocationObj);
            tr.commit();
            return budgetAllocationObj;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public BudgetAllocation updateBudgetAllocation(BudgetAllocation budgetAllocationObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            BudgetAllocation updated = ss.merge(budgetAllocationObj);
            tr.commit();
            return updated;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public BudgetAllocation deleteBudgetAllocation(BudgetAllocation budgetAllocationObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            ss.remove(ss.merge(budgetAllocationObj));
            tr.commit();
            return budgetAllocationObj;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public BudgetAllocation searchById(int id) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.get(BudgetAllocation.class, id);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<BudgetAllocation> findAll() {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT ba FROM BudgetAllocation ba ORDER BY ba.id", BudgetAllocation.class).list();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<BudgetAllocation> findBySimulation(int simulationId) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT ba FROM BudgetAllocation ba WHERE ba.allocationSimulation.id = :sid ORDER BY ba.recommendedAmount DESC", BudgetAllocation.class)
                    .setParameter("sid", simulationId)
                    .list();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<BudgetAllocation> findByHousehold(int householdId) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT ba FROM BudgetAllocation ba WHERE ba.household.id = :hid ORDER BY ba.id DESC", BudgetAllocation.class)
                    .setParameter("hid", householdId)
                    .list();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    // how many BudgetAllocation rows point to this household; used before deleting a household
    // returns -1 on a database error, so the caller can never mistake an error for "none"
    public long countByHousehold(int householdId) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT COUNT(ba) FROM BudgetAllocation ba WHERE ba.household.id = :hid", Long.class)
                    .setParameter("hid", householdId)
                    .uniqueResult();
        } catch (Exception e) {
            e.printStackTrace();
            return -1;
        }
    }
}

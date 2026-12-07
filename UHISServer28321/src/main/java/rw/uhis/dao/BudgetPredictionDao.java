package rw.uhis.dao;

import java.util.List;
import org.hibernate.Session;
import org.hibernate.Transaction;
import rw.uhis.model.BudgetPrediction;

/**
 *
 * @author hp
 */
public class BudgetPredictionDao {

    public BudgetPrediction createBudgetPrediction(BudgetPrediction budgetPredictionObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            ss.persist(budgetPredictionObj);
            tr.commit();
            return budgetPredictionObj;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public BudgetPrediction updateBudgetPrediction(BudgetPrediction budgetPredictionObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            BudgetPrediction updated = ss.merge(budgetPredictionObj);
            tr.commit();
            return updated;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public BudgetPrediction deleteBudgetPrediction(BudgetPrediction budgetPredictionObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            ss.remove(ss.merge(budgetPredictionObj));
            tr.commit();
            return budgetPredictionObj;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public BudgetPrediction searchById(int id) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.get(BudgetPrediction.class, id);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<BudgetPrediction> findAll() {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT p FROM BudgetPrediction p ORDER BY p.calculatedAt DESC", BudgetPrediction.class).list();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<BudgetPrediction> findByHousehold(int householdId) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT p FROM BudgetPrediction p WHERE p.household.id = :hid ORDER BY p.calculatedAt DESC, p.id DESC", BudgetPrediction.class)
                    .setParameter("hid", householdId)
                    .list();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public BudgetPrediction findLatestByHousehold(int householdId) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT p FROM BudgetPrediction p WHERE p.household.id = :hid ORDER BY p.calculatedAt DESC, p.id DESC", BudgetPrediction.class)
                    .setParameter("hid", householdId)
                    .setMaxResults(1)
                    .uniqueResult();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    // how many BudgetPrediction rows point to this household; used before deleting a household
    // returns -1 on a database error, so the caller can never mistake an error for "none"
    public long countByHousehold(int householdId) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT COUNT(p) FROM BudgetPrediction p WHERE p.household.id = :hid", Long.class)
                    .setParameter("hid", householdId)
                    .uniqueResult();
        } catch (Exception e) {
            e.printStackTrace();
            return -1;
        }
    }
}

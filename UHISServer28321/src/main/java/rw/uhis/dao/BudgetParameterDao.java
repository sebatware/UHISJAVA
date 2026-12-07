package rw.uhis.dao;

import java.util.List;
import org.hibernate.Session;
import org.hibernate.Transaction;
import rw.uhis.model.BudgetParameter;

/**
 *
 * @author hp
 */
public class BudgetParameterDao {

    public BudgetParameter createBudgetParameter(BudgetParameter budgetParameterObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            ss.persist(budgetParameterObj);
            tr.commit();
            return budgetParameterObj;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public BudgetParameter updateBudgetParameter(BudgetParameter budgetParameterObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            BudgetParameter updated = ss.merge(budgetParameterObj);
            tr.commit();
            return updated;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public BudgetParameter deleteBudgetParameter(BudgetParameter budgetParameterObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            ss.remove(ss.merge(budgetParameterObj));
            tr.commit();
            return budgetParameterObj;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public BudgetParameter searchById(int id) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.get(BudgetParameter.class, id);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<BudgetParameter> findAll() {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT bp FROM BudgetParameter bp ORDER BY bp.createdAt DESC", BudgetParameter.class).list();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public BudgetParameter findActive() {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT bp FROM BudgetParameter bp WHERE bp.active = true ORDER BY bp.createdAt DESC", BudgetParameter.class)
                    .setMaxResults(1)
                    .uniqueResult();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}

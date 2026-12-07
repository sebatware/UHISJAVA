package rw.uhis.dao;

import java.util.List;
import org.hibernate.Session;
import org.hibernate.Transaction;
import rw.uhis.model.Household;
import rw.uhis.model.EHouseholdStatus;
/**
 *
 * @author hp
 */
public class HouseholdDao {

    public Household createHousehold(Household householdObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            ss.persist(householdObj);
            tr.commit();
            return householdObj;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public Household updateHousehold(Household householdObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            Household updated = ss.merge(householdObj);
            tr.commit();
            return updated;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public Household deleteHousehold(Household householdObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            ss.remove(ss.merge(householdObj));
            tr.commit();
            return householdObj;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public Household searchById(int id) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.get(Household.class, id);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<Household> findAll() {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT h FROM Household h ORDER BY h.registeredAt DESC", Household.class).list();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public Household findByCode(String householdCode) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT h FROM Household h WHERE h.householdCode = :code", Household.class)
                    .setParameter("code", householdCode)
                    .setMaxResults(1)
                    .uniqueResult();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<Household> findByStatus(EHouseholdStatus status) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT h FROM Household h WHERE h.householdStatus = :status ORDER BY h.registeredAt DESC", Household.class)
                    .setParameter("status", status)
                    .list();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<Household> findByVillage(int villageId) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT h FROM Household h WHERE h.location.id = :vid ORDER BY h.householdCode", Household.class)
                    .setParameter("vid", villageId)
                    .list();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }



    public List<Household> findBySector(int sectorId) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT h FROM Household h WHERE h.location.parent.parent.id = :sid ORDER BY h.householdCode", Household.class)
                    .setParameter("sid", sectorId)
                    .list();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
   
    public String findLastCodeOfYear(int year) {
    try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
        return ss.createQuery(
                "SELECT MAX(h.householdCode) FROM Household h WHERE h.householdCode LIKE :prefix", String.class)
                .setParameter("prefix", "UHIS" + year + "%")
                .uniqueResult();
    }
}
   
}

package rw.uhis.dao;

import java.util.List;
import org.hibernate.Session;
import org.hibernate.Transaction;
import rw.uhis.model.AppUser;

/**
 *
 * @author hp
 */
public class AppUserDao {

    public AppUser createAppUser(AppUser appUserObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            ss.persist(appUserObj);
            tr.commit();
            return appUserObj;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public AppUser updateAppUser(AppUser appUserObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            AppUser updated = ss.merge(appUserObj);
            tr.commit();
            return updated;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public AppUser deleteAppUser(AppUser appUserObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            ss.remove(ss.merge(appUserObj));
            tr.commit();
            return appUserObj;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public AppUser searchById(int id) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.get(AppUser.class, id);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<AppUser> findAll() {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT u FROM AppUser u ORDER BY u.username", AppUser.class).list();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public AppUser findByUsername(String username) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT u FROM AppUser u WHERE u.username = :username", AppUser.class)
                    .setParameter("username", username)
                    .setMaxResults(1)
                    .uniqueResult();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public AppUser findByEmail(String email) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT u FROM AppUser u WHERE u.email = :email", AppUser.class)
                    .setParameter("email", email)
                    .setMaxResults(1)
                    .uniqueResult();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<AppUser> findBySector(int sectorId) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT u FROM AppUser u WHERE u.location.id = :sid ORDER BY u.fullname", AppUser.class)
                    .setParameter("sid", sectorId)
                    .list();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}

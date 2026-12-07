package rw.uhis.dao;

import java.util.List;
import org.hibernate.Session;
import org.hibernate.Transaction;
import rw.uhis.model.OtpNotification;

/**
 *
 * @author hp
 */
public class OtpNotificationDao {

    public OtpNotification createOtpNotification(OtpNotification otpNotificationObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            ss.persist(otpNotificationObj);
            tr.commit();
            return otpNotificationObj;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public OtpNotification updateOtpNotification(OtpNotification otpNotificationObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            OtpNotification updated = ss.merge(otpNotificationObj);
            tr.commit();
            return updated;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public OtpNotification deleteOtpNotification(OtpNotification otpNotificationObj) {
        Transaction tr = null;
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            tr = ss.beginTransaction();
            ss.remove(ss.merge(otpNotificationObj));
            tr.commit();
            return otpNotificationObj;
        } catch (Exception e) {
            if (tr != null) tr.rollback();
            e.printStackTrace();
            return null;
        }
    }

    public OtpNotification searchById(int id) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.get(OtpNotification.class, id);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<OtpNotification> findAll() {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT o FROM OtpNotification o ORDER BY o.createdAt DESC", OtpNotification.class).list();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    // the newest OTP of this user that has not been used yet (login checks expiry and attempts)
    public OtpNotification findLatestUnusedByUser(int userId) {
        try (Session ss = HibernateUtil.getSessionFactory().openSession()) {
            return ss.createQuery("SELECT o FROM OtpNotification o WHERE o.user.id = :uid AND o.used = false ORDER BY o.createdAt DESC", OtpNotification.class)
                    .setParameter("uid", userId)
                    .setMaxResults(1)
                    .uniqueResult();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}

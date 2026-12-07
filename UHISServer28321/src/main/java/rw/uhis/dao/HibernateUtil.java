/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package rw.uhis.dao;

import jakarta.persistence.Persistence;
import org.hibernate.SessionFactory;

/**
 *
 * @author hp
 */
public class HibernateUtil {
    private static SessionFactory sessionFactory;

    private HibernateUtil() {
    }
    
    public static synchronized SessionFactory getSessionFactory(){
    if(sessionFactory==null){
    sessionFactory=Persistence.createEntityManagerFactory("UHISPU").unwrap(SessionFactory.class);
    }
    
    return sessionFactory;
    }
}

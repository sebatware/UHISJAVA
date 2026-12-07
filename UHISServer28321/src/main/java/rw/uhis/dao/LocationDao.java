/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package rw.uhis.dao;

import java.util.List;
import org.hibernate.Session;
import org.hibernate.Transaction;
import rw.uhis.model.Location;

/**
 *
 * @author hp
 */
public class LocationDao {
    
    public Location createLocation(Location locationObj){
        Transaction tr=null;
        try (Session ss =HibernateUtil.getSessionFactory().openSession()){
            tr = ss.beginTransaction();
            ss.persist(locationObj);
            tr.commit();
            return locationObj;
        } catch (Exception e) {
            if( tr!=null) tr.rollback();
            e.printStackTrace();
                return null;
        }
    }
    
   
        public Location updateLocation(Location locationObj){
        Transaction tr=null;
        try (Session ss =HibernateUtil.getSessionFactory().openSession()){
            tr = ss.beginTransaction();
            Location updated =ss.merge(locationObj);
            tr.commit();
            return updated;
        } catch (Exception e) { 
            if( tr!=null) tr.rollback();
            e.printStackTrace();
                return null;
        }
    }
    
  public Location deleteLocation(Location locationObj){
        Transaction tr=null;
        try (Session ss =HibernateUtil.getSessionFactory().openSession()){
            tr = ss.beginTransaction();
            ss.remove(ss.merge(locationObj));
            tr.commit();
            return locationObj;
        } catch (Exception e) { 
            if( tr!=null) tr.rollback();
            e.printStackTrace();
                return null;
        }
    }
    
    public Location searchById(Location locationObj){
       
        try (Session ss =HibernateUtil.getSessionFactory().openSession()){
            
           return ss.get(Location.class,locationObj.getId());
         
        } catch (Exception e) { 
            
            e.printStackTrace();
                return null;
        }
    }
    
      public List<Location> findAll(){
       
        try (Session ss =HibernateUtil.getSessionFactory().openSession()){
            
         return  ss.createQuery("SELECT l FROM Location l ORDER BY l.name", Location.class).list();
         
        } catch (Exception e) { 
            
            e.printStackTrace();
                return null;
        }
    }
           
  
    
}

/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package rw.uhis.dao;

import java.util.List;
import org.hibernate.Session;
import org.hibernate.Transaction;
import rw.uhis.model.AllocationSimulation;

/**
 *
 * @author hp
 */
public class AllocationSimulationDao {
    
    public AllocationSimulation createAllocationSimulation(AllocationSimulation allocationSimulationObj){
        Transaction tr=null;
        try (Session ss =HibernateUtil.getSessionFactory().openSession()){
            tr = ss.beginTransaction();
            ss.persist(allocationSimulationObj);
            tr.commit();
            return allocationSimulationObj;
        } catch (Exception e) {
            if( tr!=null) tr.rollback();
            e.printStackTrace();
                return null;
        }
    }
    
   
        public AllocationSimulation updateAllocationSimulation(AllocationSimulation allocationSimulationObj){
        Transaction tr=null;
        try (Session ss =HibernateUtil.getSessionFactory().openSession()){
            tr = ss.beginTransaction();
            AllocationSimulation updated =ss.merge(allocationSimulationObj);
            tr.commit();
            return updated;
        } catch (Exception e) { 
            if( tr!=null) tr.rollback();
            e.printStackTrace();
                return null;
        }
    }
    
  public AllocationSimulation deleteAllocationSimulation(AllocationSimulation allocationSimulationObj){
        Transaction tr=null;
        try (Session ss =HibernateUtil.getSessionFactory().openSession()){
            tr = ss.beginTransaction();
            ss.remove(ss.merge(allocationSimulationObj));
            tr.commit();
            return allocationSimulationObj;
        } catch (Exception e) { 
            if( tr!=null) tr.rollback();
            e.printStackTrace();
                return null;
        }
    }
    
    public AllocationSimulation searchById(AllocationSimulation allocationSimulationObj){
       
        try (Session ss =HibernateUtil.getSessionFactory().openSession()){
            
           return ss.get(AllocationSimulation.class,allocationSimulationObj.getId());
         
        } catch (Exception e) { 
            
            e.printStackTrace();
                return null;
        }
    }
    
      public List<AllocationSimulation> findAll(){
       
        try (Session ss =HibernateUtil.getSessionFactory().openSession()){
            
         return  ss.createQuery("SELECT a FROM AllocationSimulation a ORDER BY a.id DESC", AllocationSimulation.class).list();
         
        } catch (Exception e) { 
            
            e.printStackTrace();
                return null;
        }
    }
           

    
}

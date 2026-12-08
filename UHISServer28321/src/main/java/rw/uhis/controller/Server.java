/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package rw.uhis.controller;

import org.hibernate.Hibernate;
import rw.uhis.dao.HibernateUtil;

/**
 *
 * @author hp
 */
public class Server {
    public static void main(String[] args) {
        HibernateUtil.getSessionFactory();
        System.out.println("DataBase Ready");
    }
}

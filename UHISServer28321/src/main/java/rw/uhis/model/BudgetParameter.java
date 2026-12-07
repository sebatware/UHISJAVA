/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package rw.uhis.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 *
 * @author hp
 */
@Entity
public class BudgetParameter implements  Serializable{
    private static final long serialVersionUID=1L;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
   private int id;
   private String version;
   private BigDecimal foodPerPerson;
   private  BigDecimal educationPerChild;
   private BigDecimal healthPerPerson;
   private BigDecimal housingPerHousehold;
   private BigDecimal elderlyExtra;
   private BigDecimal disabilityExtra;
   private boolean active;
   private LocalDateTime  createdAt;
   
    @ManyToOne
    @JoinColumn(name = "createdBy")
    private AppUser createdBy;

    public BudgetParameter() {
    }

    public BudgetParameter(int id, String version, BigDecimal foodPerPerson, BigDecimal educationPerChild, BigDecimal healthPerPerson, BigDecimal housingPerHousehold, BigDecimal elderlyExtra, BigDecimal disabilityExtra, boolean active, LocalDateTime createdAt, AppUser createdBy) {
        this.id = id;
        this.version = version;
        this.foodPerPerson = foodPerPerson;
        this.educationPerChild = educationPerChild;
        this.healthPerPerson = healthPerPerson;
        this.housingPerHousehold = housingPerHousehold;
        this.elderlyExtra = elderlyExtra;
        this.disabilityExtra = disabilityExtra;
        this.active = active;
        this.createdAt = createdAt;
        this.createdBy = createdBy;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public BigDecimal getFoodPerPerson() {
        return foodPerPerson;
    }

    public void setFoodPerPerson(BigDecimal foodPerPerson) {
        this.foodPerPerson = foodPerPerson;
    }

    public BigDecimal getEducationPerChild() {
        return educationPerChild;
    }

    public void setEducationPerChild(BigDecimal educationPerChild) {
        this.educationPerChild = educationPerChild;
    }

    public BigDecimal getHealthPerPerson() {
        return healthPerPerson;
    }

    public void setHealthPerPerson(BigDecimal healthPerPerson) {
        this.healthPerPerson = healthPerPerson;
    }

    public BigDecimal getHousingPerHousehold() {
        return housingPerHousehold;
    }

    public void setHousingPerHousehold(BigDecimal housingPerHousehold) {
        this.housingPerHousehold = housingPerHousehold;
    }

    public BigDecimal getElderlyExtra() {
        return elderlyExtra;
    }

    public void setElderlyExtra(BigDecimal elderlyExtra) {
        this.elderlyExtra = elderlyExtra;
    }

    public BigDecimal getDisabilityExtra() {
        return disabilityExtra;
    }

    public void setDisabilityExtra(BigDecimal disabilityExtra) {
        this.disabilityExtra = disabilityExtra;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public AppUser getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(AppUser createdBy) {
        this.createdBy = createdBy;
    }
    
    
    
    
   
}

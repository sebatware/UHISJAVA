/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package rw.uhis.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import java.io.Serializable;
import java.math.BigDecimal;

import java.time.LocalDateTime;

/**
 *
 * @author hp
 */
@Entity
public class HouseholdAssessment implements  Serializable{
    private static final long serialVersionUID=1L;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    private BigDecimal monthlyIncome;
    private String housingCondition;
    private String roofMaterial;
    private String waterSource;
    private String electricity;
    @Enumerated(EnumType.STRING)
    private EfoodStatus foodSecurity;
    private BigDecimal landSizeHa;
    @Enumerated(EnumType.STRING)
    private EAssessmentStatus assessmentStatus;
    private String supervisorComment;
    private LocalDateTime reviewedAt;
    
     @OneToOne
     @JoinColumn(name = "household",unique = true)
     private Household household;
     
     @ManyToOne
     @JoinColumn(name = "reviewedBy")
     private AppUser reviewedBy;

    public HouseholdAssessment() {
    }

    public HouseholdAssessment(int id, BigDecimal monthlyIncome, String housingCondition, String roofMaterial, String waterSource, String electricity, EfoodStatus foodSecurity, BigDecimal landSizeHa, EAssessmentStatus assessmentStatus, String supervisorComment, LocalDateTime reviewedAt, Household household, AppUser reviewedBy) {
        this.id = id;
        this.monthlyIncome = monthlyIncome;
        this.housingCondition = housingCondition;
        this.roofMaterial = roofMaterial;
        this.waterSource = waterSource;
        this.electricity = electricity;
        this.foodSecurity = foodSecurity;
        this.landSizeHa = landSizeHa;
        this.assessmentStatus = assessmentStatus;
        this.supervisorComment = supervisorComment;
        this.reviewedAt = reviewedAt;
        this.household = household;
        this.reviewedBy = reviewedBy;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public BigDecimal getMonthlyIncome() {
        return monthlyIncome;
    }

    public void setMonthlyIncome(BigDecimal monthlyIncome) {
        this.monthlyIncome = monthlyIncome;
    }

    public String getHousingCondition() {
        return housingCondition;
    }

    public void setHousingCondition(String housingCondition) {
        this.housingCondition = housingCondition;
    }

    public String getRoofMaterial() {
        return roofMaterial;
    }

    public void setRoofMaterial(String roofMaterial) {
        this.roofMaterial = roofMaterial;
    }

    public String getWaterSource() {
        return waterSource;
    }

    public void setWaterSource(String waterSource) {
        this.waterSource = waterSource;
    }

    public String getElectricity() {
        return electricity;
    }

    public void setElectricity(String electricity) {
        this.electricity = electricity;
    }

    public EfoodStatus getFoodSecurity() {
        return foodSecurity;
    }

    public void setFoodSecurity(EfoodStatus foodSecurity) {
        this.foodSecurity = foodSecurity;
    }

    public BigDecimal getLandSizeHa() {
        return landSizeHa;
    }

    public void setLandSizeHa(BigDecimal landSizeHa) {
        this.landSizeHa = landSizeHa;
    }

    public EAssessmentStatus getAssessmentStatus() {
        return assessmentStatus;
    }

    public void setAssessmentStatus(EAssessmentStatus assessmentStatus) {
        this.assessmentStatus = assessmentStatus;
    }

    public String getSupervisorComment() {
        return supervisorComment;
    }

    public void setSupervisorComment(String supervisorComment) {
        this.supervisorComment = supervisorComment;
    }

    public LocalDateTime getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(LocalDateTime reviewedAt) {
        this.reviewedAt = reviewedAt;
    }

    public Household getHousehold() {
        return household;
    }

    public void setHousehold(Household household) {
        this.household = household;
    }

    public AppUser getReviewedBy() {
        return reviewedBy;
    }

    public void setReviewedBy(AppUser reviewedBy) {
        this.reviewedBy = reviewedBy;
    }
     
     
     
    
    
    
    

}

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
import java.time.LocalDate;

/**
 *
 * @author hp
 */
@Entity
public class BudgetPrediction implements  Serializable{
    private static final long serialVersionUID=1L;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    private  String  inputsUsed;
    private BigDecimal estimatedNeeds;
    private BigDecimal supportGap;
    private LocalDate calculatedAt;
    
    @ManyToOne
    @JoinColumn(name = "budgetParameter")
    private BudgetParameter budgetParameter;
    
    @ManyToOne
    @JoinColumn(name = "household")
    private Household household;
    
    @ManyToOne
    @JoinColumn(name = "calculatedBy")
    private AppUser calculatedBy;

    public BudgetPrediction() {
    }

    public BudgetPrediction(int id, String inputsUsed, BigDecimal estimatedNeeds, BigDecimal supportGap, LocalDate calculatedAt, BudgetParameter budgetParameter, Household household, AppUser calculatedBy) {
        this.id = id;
        this.inputsUsed = inputsUsed;
        this.estimatedNeeds = estimatedNeeds;
        this.supportGap = supportGap;
        this.calculatedAt = calculatedAt;
        this.budgetParameter = budgetParameter;
        this.household = household;
        this.calculatedBy = calculatedBy;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getInputsUsed() {
        return inputsUsed;
    }

    public void setInputsUsed(String inputsUsed) {
        this.inputsUsed = inputsUsed;
    }

    public BigDecimal getEstimatedNeeds() {
        return estimatedNeeds;
    }

    public void setEstimatedNeeds(BigDecimal estimatedNeeds) {
        this.estimatedNeeds = estimatedNeeds;
    }

    public BigDecimal getSupportGap() {
        return supportGap;
    }

    public void setSupportGap(BigDecimal supportGap) {
        this.supportGap = supportGap;
    }

    public LocalDate getCalculatedAt() {
        return calculatedAt;
    }

    public void setCalculatedAt(LocalDate calculatedAt) {
        this.calculatedAt = calculatedAt;
    }

    public BudgetParameter getBudgetParameter() {
        return budgetParameter;
    }

    public void setBudgetParameter(BudgetParameter budgetParameter) {
        this.budgetParameter = budgetParameter;
    }

    public Household getHousehold() {
        return household;
    }

    public void setHousehold(Household household) {
        this.household = household;
    }

    public AppUser getCalculatedBy() {
        return calculatedBy;
    }

    public void setCalculatedBy(AppUser calculatedBy) {
        this.calculatedBy = calculatedBy;
    }
    
    
    
    
    
}

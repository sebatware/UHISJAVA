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

/**
 *
 * @author hp
 */
@Entity
public class BudgetAllocation implements  Serializable{
    private static final long serialVersionUID=1L;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    private BigDecimal recommendedAmount;
    private boolean fullyCovered;
    
    @ManyToOne
    @JoinColumn(name = "allocationSimulation")
    private AllocationSimulation allocationSimulation;
    
    @ManyToOne
    @JoinColumn(name = "household_id")
    private Household household;

    public BudgetAllocation() {
    }

    public BudgetAllocation(int id, BigDecimal recommendedAmount, boolean fullyCovered, AllocationSimulation allocationStimulation, Household household) {
        this.id = id;
        this.recommendedAmount = recommendedAmount;
        this.fullyCovered = fullyCovered;
        this.allocationSimulation = allocationStimulation;
        this.household = household;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public BigDecimal getRecommendedAmount() {
        return recommendedAmount;
    }

    public void setRecommendedAmount(BigDecimal recommendedAmount) {
        this.recommendedAmount = recommendedAmount;
    }

    public boolean isFullyCovered() {
        return fullyCovered;
    }

    public void setFullyCovered(boolean fullyCovered) {
        this.fullyCovered = fullyCovered;
    }

    public AllocationSimulation getAllocationStimulation() {
        return allocationSimulation;
    }

    public void setAllocationStimulation(AllocationSimulation allocationStimulation) {
        this.allocationSimulation = allocationStimulation;
    }

    public Household getHousehold() {
        return household;
    }

    public void setHousehold(Household household) {
        this.household = household;
    }
    
    
    
    
    
    
}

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
import java.io.Serializable;
import java.math.BigDecimal;

import java.time.LocalDateTime;

/**
 *
 * @author hp
 */
@Entity
public class AllocationSimulation implements  Serializable{
    private static final long serialVersionUID=1L;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    private BigDecimal availableBudget; 
    private BigDecimal totalAllocated;
    private BigDecimal remaining;
    @Enumerated(EnumType.STRING)       
    private EAllocationStatus status; 
    private LocalDateTime approvedAt;
    
    @ManyToOne
    @JoinColumn(name = "governmentProgram")
    private GovernmentProgram governmentProgram;
    
    @ManyToOne
    @JoinColumn(name = "createdBy")
    private AppUser createdBy;
    
    @ManyToOne
    @JoinColumn(name = "approvedBy")
    private AppUser approvedBy;

    public AllocationSimulation() {
    }

    public AllocationSimulation(int id, BigDecimal availableBudget, BigDecimal totalAllocated, BigDecimal remaining, EAllocationStatus status, LocalDateTime approvedAt, GovernmentProgram governmentProgram, AppUser createdBy, AppUser approvedBy) {
        this.id = id;
        this.availableBudget = availableBudget;
        this.totalAllocated = totalAllocated;
        this.remaining = remaining;
        this.status = status;
        this.approvedAt = approvedAt;
        this.governmentProgram = governmentProgram;
        this.createdBy = createdBy;
        this.approvedBy = approvedBy;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public BigDecimal getAvailableBudget() {
        return availableBudget;
    }

    public void setAvailableBudget(BigDecimal availableBudget) {
        this.availableBudget = availableBudget;
    }

    public BigDecimal getTotalAllocated() {
        return totalAllocated;
    }

    public void setTotalAllocated(BigDecimal totalAllocated) {
        this.totalAllocated = totalAllocated;
    }

    public BigDecimal getRemaining() {
        return remaining;
    }

    public void setRemaining(BigDecimal remaining) {
        this.remaining = remaining;
    }

    public EAllocationStatus getStatus() {
        return status;
    }

    public void setStatus(EAllocationStatus status) {
        this.status = status;
    }

    public LocalDateTime getApprovedAt() {
        return approvedAt;
    }

    public void setApprovedAt(LocalDateTime approvedAt) {
        this.approvedAt = approvedAt;
    }

    public GovernmentProgram getGovernmentProgram() {
        return governmentProgram;
    }

    public void setGovernmentProgram(GovernmentProgram governmentProgram) {
        this.governmentProgram = governmentProgram;
    }

    public AppUser getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(AppUser createdBy) {
        this.createdBy = createdBy;
    }

    public AppUser getApprovedBy() {
        return approvedBy;
    }

    public void setApprovedBy(AppUser approvedBy) {
        this.approvedBy = approvedBy;
    }
    
    
    
    
}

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
import java.time.LocalDate;


/**
 *
 * @author hp
 */
@Entity
public class HouseholdProgram implements  Serializable{
    private static final long serialVersionUID=1L;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    private String eligibility;
    private LocalDate enrolledOn;
    @Enumerated(EnumType.STRING)
    private EStatus status;
    
    @ManyToOne
    @JoinColumn(name = "household_id")
    private Household household;
    
    @ManyToOne
    @JoinColumn(name = "governmentprogram_id")
    private GovernmentProgram governmentProgram;
    
    @ManyToOne
    @JoinColumn(name = "verifiedBy")
    private AppUser verifiedBy;

    public HouseholdProgram() {
    }

    public HouseholdProgram(int id, String eligibility, LocalDate enrolledOn, EStatus status, Household household, GovernmentProgram governmentProgram, AppUser verifiedBy) {
        this.id = id;
        this.eligibility = eligibility;
        this.enrolledOn = enrolledOn;
        this.status = status;
        this.household = household;
        this.governmentProgram = governmentProgram;
        this.verifiedBy = verifiedBy;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getEligibility() {
        return eligibility;
    }

    public void setEligibility(String eligibility) {
        this.eligibility = eligibility;
    }

    public LocalDate getEnrolledOn() {
        return enrolledOn;
    }

    public void setEnrolledOn(LocalDate enrolledOn) {
        this.enrolledOn = enrolledOn;
    }

    public EStatus getStatus() {
        return status;
    }

    public void setStatus(EStatus status) {
        this.status = status;
    }

    public Household getHousehold() {
        return household;
    }

    public void setHousehold(Household household) {
        this.household = household;
    }

    public GovernmentProgram getGovernmentProgram() {
        return governmentProgram;
    }

    public void setGovernmentProgram(GovernmentProgram governmentProgram) {
        this.governmentProgram = governmentProgram;
    }

    public AppUser getVerifiedBy() {
        return verifiedBy;
    }

    public void setVerifiedBy(AppUser verifiedBy) {
        this.verifiedBy = verifiedBy;
    }
    
    
    
    
    


    
    
}

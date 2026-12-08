/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package rw.uhis.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

/**
 *
 * @author hp
 */
@Entity
public class Household implements  Serializable{
    private static final long serialVersionUID=1L;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    @Column(unique = true ,nullable = false)
    private String householdCode;
    @Enumerated(EnumType.STRING)
    private EHouseholdStatus householdStatus;
    private LocalDateTime registeredAt;
    @ManyToOne
    @JoinColumn(name = "household_location")
    private Location location;
    @ManyToOne
    @JoinColumn(name = "registeredBy")
    private AppUser registeredBy;
    @OneToMany(mappedBy = "household")
    private Set<HouseholdMember> householdMembers;
    
    public Household() {
    }

    public Household(int id, String householdCode, EHouseholdStatus householdStatus, LocalDateTime registeredAt, Location location, AppUser registeredBy, Set<HouseholdMember> householdMembers) {
        this.id = id;
        this.householdCode = householdCode;
        this.householdStatus = householdStatus;
        this.registeredAt = registeredAt;
        this.location = location;
        this.registeredBy = registeredBy;
        this.householdMembers = householdMembers;
    }

  

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getHouseholdCode() {
        return householdCode;
    }

    public void setHouseholdCode(String householdCode) {
        this.householdCode = householdCode;
    }

    public EHouseholdStatus getHouseholdStatus() {
        return householdStatus;
    }

    public void setHouseholdStatus(EHouseholdStatus householdStatus) {
        this.householdStatus = householdStatus;
    }

    public LocalDateTime getRegisteredAt() {
        return registeredAt;
    }

    public void setRegisteredAt(LocalDateTime registeredAt) {
        this.registeredAt = registeredAt;
    }

    public Location getLocation() {
        return location;
    }

    public void setLocation(Location location) {
        this.location = location;
    }

    public AppUser getRegisteredBy() {
        return registeredBy;
    }

    public void setRegisteredBy(AppUser registeredBy) {
        this.registeredBy = registeredBy;
    }

    public Set<HouseholdMember> getHouseholdMembers() {
        return householdMembers;
    }

    public void setHouseholdMembers(Set<HouseholdMember> householdMembers) {
        this.householdMembers = householdMembers;
    }
    

     
    
    
    
    
    
}

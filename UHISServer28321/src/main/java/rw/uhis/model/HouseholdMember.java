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
public class HouseholdMember implements  Serializable{
    private static final long serialVersionUID=1L;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    private String fullname;
    private String nid;
    @Enumerated(EnumType.STRING)
    private EGender gender;
    private LocalDate dob;
    @Enumerated(EnumType.STRING)
    private EFamilyRelationship relationship;
    private String education;
    private boolean inSchool;
    private String employment;
    private boolean hasDisability;
    private String phoneNumber;
    @ManyToOne
    @JoinColumn(name = "household")
    private Household household;

    public HouseholdMember() {
    }

    public HouseholdMember(int id, String fullname, String nid, EGender gender, LocalDate dob, EFamilyRelationship relationship, String education, boolean inSchool, String employment, boolean hasDisability, String phoneNumber, Household household) {
        this.id = id;
        this.fullname = fullname;
        this.nid = nid;
        this.gender = gender;
        this.dob = dob;
        this.relationship = relationship;
        this.education = education;
        this.inSchool = inSchool;
        this.employment = employment;
        this.hasDisability = hasDisability;
        this.phoneNumber = phoneNumber;
        this.household = household;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getFullname() {
        return fullname;
    }

    public void setFullname(String fullname) {
        this.fullname = fullname;
    }

    public String getNid() {
        return nid;
    }

    public void setNid(String nid) {
        this.nid = nid;
    }

    public EGender getGender() {
        return gender;
    }

    public void setGender(EGender gender) {
        this.gender = gender;
    }

    public LocalDate getDob() {
        return dob;
    }

    public void setDob(LocalDate dob) {
        this.dob = dob;
    }

    public EFamilyRelationship getRelationship() {
        return relationship;
    }

    public void setRelationship(EFamilyRelationship relationship) {
        this.relationship = relationship;
    }

    public String getEducation() {
        return education;
    }

    public void setEducation(String education) {
        this.education = education;
    }

    public boolean isInSchool() {
        return inSchool;
    }

    public void setInSchool(boolean inSchool) {
        this.inSchool = inSchool;
    }

    public String getEmployment() {
        return employment;
    }

    public void setEmployment(String employment) {
        this.employment = employment;
    }

    public boolean isHasDisability() {
        return hasDisability;
    }

    public void setHasDisability(boolean hasDisability) {
        this.hasDisability = hasDisability;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public Household getHousehold() {
        return household;
    }

    public void setHousehold(Household household) {
        this.household = household;
    }
    
    
 
    
}

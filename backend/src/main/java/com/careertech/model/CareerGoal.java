package com.careertech.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class CareerGoal {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(length = 128) private String userId;
    private String currentRole;
    private String targetRole;
    private String location;
    private String experience;
    @Column(length = 2000) private String skills;
    private String salaryRange;
    private Instant updatedAt = Instant.now();

    public Long getId(){return id;}
    public String getUserId(){return userId;}
    public void setUserId(String v){userId=v;}
    public String getCurrentRole(){return currentRole;}
    public void setCurrentRole(String v){currentRole=v;}
    public String getTargetRole(){return targetRole;}
    public void setTargetRole(String v){targetRole=v;}
    public String getLocation(){return location;}
    public void setLocation(String v){location=v;}
    public String getExperience(){return experience;}
    public void setExperience(String v){experience=v;}
    public String getSkills(){return skills;}
    public void setSkills(String v){skills=v;}
    public String getSalaryRange(){return salaryRange;}
    public void setSalaryRange(String v){salaryRange=v;}
    public Instant getUpdatedAt(){return updatedAt;}
    public void setUpdatedAt(Instant v){updatedAt=v;}
}

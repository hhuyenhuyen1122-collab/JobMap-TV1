package com.jobmap.server.model;

import jakarta.persistence.*;

@Entity
@Table(name = "companies")
public class Company {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(unique = true, nullable = false)
    public String ownerId = "";
    public String name = "";
    public String shortName = "";
    public String taxCode = "";
    public String industry = "";
    @Column(name = "company_size")
    public String size = "";
    public int foundedYear;
    public String website = "";
    public String address = "";
    public double latitude;
    public double longitude;
    @Column(length = 4000)
    public String description = "";
    @Column(length = 2000)
    public String benefits = "";
    public String logoUri = "";
    public String coverUri = "";
    public boolean verified;
}

package com.lochan.housing.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "listings")
public class Listing {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 8)
    private String countryCode;

    @Column(nullable = false, length = 120)
    private String city;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 300)
    private String address;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, length = 16)
    private String listingMode; // BUY or RENT

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal price;

    @Column(precision = 18, scale = 2)
    private BigDecimal areaAvgPrice;

    @Column(nullable = false, length = 8)
    private String currency;

    private int beds = 1;
    private int baths = 1;
    private int sqft = 500;

    @Column(nullable = false, length = 150)
    private String ownerName;

    private boolean ownerIdVerified = false;
    private String proofDocHash;
    private String imageHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ListingStatus status = ListingStatus.PENDING_AI;

    private int aiScore = 0;

    @Column(columnDefinition = "TEXT")
    private String aiNotes;

    private int reportCount = 0;
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCountryCode() { return countryCode; }
    public void setCountryCode(String countryCode) { this.countryCode = countryCode; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getListingMode() { return listingMode; }
    public void setListingMode(String listingMode) { this.listingMode = listingMode; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public BigDecimal getAreaAvgPrice() { return areaAvgPrice; }
    public void setAreaAvgPrice(BigDecimal areaAvgPrice) { this.areaAvgPrice = areaAvgPrice; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public int getBeds() { return beds; }
    public void setBeds(int beds) { this.beds = beds; }
    public int getBaths() { return baths; }
    public void setBaths(int baths) { this.baths = baths; }
    public int getSqft() { return sqft; }
    public void setSqft(int sqft) { this.sqft = sqft; }
    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
    public boolean isOwnerIdVerified() { return ownerIdVerified; }
    public void setOwnerIdVerified(boolean ownerIdVerified) { this.ownerIdVerified = ownerIdVerified; }
    public String getProofDocHash() { return proofDocHash; }
    public void setProofDocHash(String proofDocHash) { this.proofDocHash = proofDocHash; }
    public String getImageHash() { return imageHash; }
    public void setImageHash(String imageHash) { this.imageHash = imageHash; }
    public ListingStatus getStatus() { return status; }
    public void setStatus(ListingStatus status) { this.status = status; }
    public int getAiScore() { return aiScore; }
    public void setAiScore(int aiScore) { this.aiScore = aiScore; }
    public String getAiNotes() { return aiNotes; }
    public void setAiNotes(String aiNotes) { this.aiNotes = aiNotes; }
    public int getReportCount() { return reportCount; }
    public void setReportCount(int reportCount) { this.reportCount = reportCount; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}

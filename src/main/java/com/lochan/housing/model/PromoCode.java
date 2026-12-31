package com.lochan.housing.model;

import jakarta.persistence.*;

@Entity
@Table(name = "promo_codes")
public class PromoCode {
    @Id
    @Column(length = 64)
    private String code;

    private int discountPercent;
    private boolean active = true;
    private String description;

    public PromoCode() {}
    public PromoCode(String code, int discountPercent, boolean active, String description) {
        this.code = code;
        this.discountPercent = discountPercent;
        this.active = active;
        this.description = description;
    }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public int getDiscountPercent() { return discountPercent; }
    public void setDiscountPercent(int discountPercent) { this.discountPercent = discountPercent; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}

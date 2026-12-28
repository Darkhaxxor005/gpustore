package com.example.gpustore.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "gpus")
public class Gpu {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // --- Required Core Fields ---
    @Column(nullable = false)
    private String modelName;          // e.g., ASUS Dual RTX 4070 Super 12GB OC

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private Integer stockQuantity;

    // --- Brand, Photo & Visibility (Nullable) ---
    private String brand;              // NVIDIA, AMD, Intel
    private Integer warrantyMonths;    // e.g., 36
    private String imagePath;          // e.g., /uploads/gpus/abc.jpg
    private boolean active = true;

    // --- Consumer Performance & Use-Case (Nullable) ---
    private Integer vramGb;            // e.g., 8, 12, 16, 24
    private String vramType;           // e.g., GDDR6, GDDR6X, GDDR7
    private String targetResolution;   // e.g., 1080p, 1440p, 4K
    private String bestFor;            // e.g., 1440p Gaming, Video Editing, 3D/AI
    private String keyFeatures;        // e.g., DLSS 3.5, Ray Tracing, AV1 Encoding

    // --- PC Compatibility (Nullable) ---
    private Integer recommendedPsuWatts; // e.g., 650
    private String coolingType;          // e.g., Single Fan, Dual Fan, Triple Fan
    private Integer lengthMm;            // e.g., 267 (case clearance check)
    private String displayOutputs;       // e.g., 1x HDMI 2.1, 3x DisplayPort 1.4a

    // --- Extra Shopkeeper Note (Nullable) ---
    @Column(length = 1000)
    private String description;

    public Gpu() {
    }

    public boolean isInStock() {
        return stockQuantity != null && stockQuantity > 0;
    }

    private String clean(String value) {
        return (value != null && value.isBlank()) ? null : value;
    }

    // --- Getters and Setters ---
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getModelName() { return modelName; }
    public void setModelName(String modelName) { this.modelName = modelName; }

    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }

    public Integer getStockQuantity() { return stockQuantity; }
    public void setStockQuantity(Integer stockQuantity) { this.stockQuantity = stockQuantity; }

    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = clean(brand); }

    public Integer getWarrantyMonths() { return warrantyMonths; }
    public void setWarrantyMonths(Integer warrantyMonths) { this.warrantyMonths = warrantyMonths; }

    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public Integer getVramGb() { return vramGb; }
    public void setVramGb(Integer vramGb) { this.vramGb = vramGb; }

    public String getVramType() { return vramType; }
    public void setVramType(String vramType) { this.vramType = clean(vramType); }

    public String getTargetResolution() { return targetResolution; }
    public void setTargetResolution(String targetResolution) { this.targetResolution = clean(targetResolution); }

    public String getBestFor() { return bestFor; }
    public void setBestFor(String bestFor) { this.bestFor = clean(bestFor); }

    public String getKeyFeatures() { return keyFeatures; }
    public void setKeyFeatures(String keyFeatures) { this.keyFeatures = clean(keyFeatures); }

    public Integer getRecommendedPsuWatts() { return recommendedPsuWatts; }
    public void setRecommendedPsuWatts(Integer recommendedPsuWatts) { this.recommendedPsuWatts = recommendedPsuWatts; }

    public String getCoolingType() { return coolingType; }
    public void setCoolingType(String coolingType) { this.coolingType = clean(coolingType); }

    public Integer getLengthMm() { return lengthMm; }
    public void setLengthMm(Integer lengthMm) { this.lengthMm = lengthMm; }

    public String getDisplayOutputs() { return displayOutputs; }
    public void setDisplayOutputs(String displayOutputs) { this.displayOutputs = clean(displayOutputs); }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = clean(description); }
}
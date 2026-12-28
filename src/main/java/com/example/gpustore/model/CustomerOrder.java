package com.example.gpustore.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "customer_orders")
public class CustomerOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 32)
    private String orderCode;

    // Product snapshot (preserves historical details even if GPU is edited/deleted)
    private Long gpuId;

    @Column(nullable = false)
    private String gpuModelName;

    private String gpuBrand;
    private String gpuImagePath;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false)
    private Integer quantity;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalPrice;

    // Customer & Delivery Info
    @Column(nullable = false)
    private String customerName;

    @Column(nullable = false, length = 40)
    private String customerPhone;

    private String customerEmail;

    @Column(nullable = false)
    private String city;

    @Column(nullable = false, length = 500)
    private String deliveryAddress;

    @Column(length = 500)
    private String notes;

    // Tracking & Payment placeholder
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status = OrderStatus.PENDING;

    @Column(nullable = false, length = 60)
    private String paymentStatus = "PENDING (Gateway Coming Soon)";

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public CustomerOrder() {
    }

    @PrePersist
    public void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }

    private String clean(String value) {
        return (value != null && value.isBlank()) ? null : (value != null ? value.trim() : null);
    }

    // --- Getters and Setters ---
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getOrderCode() { return orderCode; }
    public void setOrderCode(String orderCode) { this.orderCode = orderCode; }

    public Long getGpuId() { return gpuId; }
    public void setGpuId(Long gpuId) { this.gpuId = gpuId; }

    public String getGpuModelName() { return gpuModelName; }
    public void setGpuModelName(String gpuModelName) { this.gpuModelName = gpuModelName; }

    public String getGpuBrand() { return gpuBrand; }
    public void setGpuBrand(String gpuBrand) { this.gpuBrand = gpuBrand; }

    public String getGpuImagePath() { return gpuImagePath; }
    public void setGpuImagePath(String gpuImagePath) { this.gpuImagePath = gpuImagePath; }

    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }

    public BigDecimal getTotalPrice() { return totalPrice; }
    public void setTotalPrice(BigDecimal totalPrice) { this.totalPrice = totalPrice; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName != null ? customerName.trim() : null; }

    public String getCustomerPhone() { return customerPhone; }
    public void setCustomerPhone(String customerPhone) { this.customerPhone = customerPhone != null ? customerPhone.trim() : null; }

    public String getCustomerEmail() { return customerEmail; }
    public void setCustomerEmail(String customerEmail) { this.customerEmail = clean(customerEmail); }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city != null ? city.trim() : null; }

    public String getDeliveryAddress() { return deliveryAddress; }
    public void setDeliveryAddress(String deliveryAddress) { this.deliveryAddress = deliveryAddress != null ? deliveryAddress.trim() : null; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = clean(notes); }

    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }

    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
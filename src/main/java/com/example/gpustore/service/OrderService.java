package com.example.gpustore.service;

import com.example.gpustore.model.CustomerOrder;
import com.example.gpustore.model.Gpu;
import com.example.gpustore.model.OrderStatus;
import com.example.gpustore.repository.GpuRepository;
import com.example.gpustore.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

@Service
public class OrderService {

    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final OrderRepository orderRepository;
    private final GpuRepository gpuRepository;

    public OrderService(OrderRepository orderRepository, GpuRepository gpuRepository) {
        this.orderRepository = orderRepository;
        this.gpuRepository = gpuRepository;
    }

    @Transactional
    public CustomerOrder placeOrder(Long gpuId,
                                    Integer quantity,
                                    String fullName,
                                    String phone,
                                    String email,
                                    String city,
                                    String deliveryAddress,
                                    String notes) {
        if (isBlank(fullName) || isBlank(phone) || isBlank(city) || isBlank(deliveryAddress)) {
            throw new IllegalArgumentException("Please fill in your name, phone, city, and delivery address.");
        }
        if (quantity == null || quantity < 1) {
            throw new IllegalArgumentException("Quantity must be at least 1.");
        }

        Gpu gpu = gpuRepository.findById(gpuId)
                .filter(Gpu::isActive)
                .orElseThrow(() -> new IllegalArgumentException("This GPU is no longer available."));

        if (gpu.getStockQuantity() < quantity) {
            throw new IllegalArgumentException("Only " + gpu.getStockQuantity() + " unit(s) currently in stock.");
        }

        // Deduct stock atomically
        gpu.setStockQuantity(gpu.getStockQuantity() - quantity);
        gpuRepository.save(gpu);

        // Always compute total on the server
        BigDecimal totalPrice = gpu.getPrice().multiply(BigDecimal.valueOf(quantity));

        CustomerOrder order = new CustomerOrder();
        order.setOrderCode(generateUniqueOrderCode());
        order.setGpuId(gpu.getId());
        order.setGpuModelName(gpu.getModelName());
        order.setGpuBrand(gpu.getBrand());
        order.setGpuImagePath(gpu.getImagePath());
        order.setUnitPrice(gpu.getPrice());
        order.setQuantity(quantity);
        order.setTotalPrice(totalPrice);
        order.setCustomerName(fullName);
        order.setCustomerPhone(phone);
        order.setCustomerEmail(email);
        order.setCity(city);
        order.setDeliveryAddress(deliveryAddress);
        order.setNotes(notes);
        order.setStatus(OrderStatus.PENDING);
        order.setPaymentStatus("PENDING (Gateway Coming Soon)");

        return orderRepository.save(order);
    }

    public Optional<CustomerOrder> getByOrderCode(String orderCode) {
        if (orderCode == null || orderCode.isBlank()) {
            return Optional.empty();
        }
        return orderRepository.findByOrderCode(orderCode.trim().toUpperCase(java.util.Locale.ROOT));
    }

    public Optional<CustomerOrder> getById(Long id) {
        return orderRepository.findById(id);
    }

    public List<CustomerOrder> getAllOrders() {
        return orderRepository.findAllByOrderByCreatedAtDesc();
    }

    public List<CustomerOrder> filterOrders(String keyword, OrderStatus status) {
        return orderRepository.filterOrders(keyword, status);
    }

    @Transactional
    public void updateOrderStatus(Long orderId, OrderStatus newStatus) {
        CustomerOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found."));

        OrderStatus oldStatus = order.getStatus();
        if (oldStatus == newStatus) {
            return;
        }

        // Restore stock if moving into CANCELLED
        if (newStatus == OrderStatus.CANCELLED && oldStatus != OrderStatus.CANCELLED) {
            if (order.getGpuId() != null) {
                gpuRepository.findById(order.getGpuId()).ifPresent(gpu -> {
                    gpu.setStockQuantity(gpu.getStockQuantity() + order.getQuantity());
                    gpuRepository.save(gpu);
                });
            }
        }
        // Re-deduct stock if reactivating a previously CANCELLED order
        else if (oldStatus == OrderStatus.CANCELLED && newStatus != OrderStatus.CANCELLED) {
            if (order.getGpuId() == null) {
                throw new IllegalStateException("Cannot reactivate order: GPU record is unavailable.");
            }
            Gpu gpu = gpuRepository.findById(order.getGpuId())
                    .orElseThrow(() -> new IllegalStateException("Cannot reactivate order: GPU was deleted from inventory."));
            if (gpu.getStockQuantity() < order.getQuantity()) {
                throw new IllegalStateException("Not enough stock to reactivate this order (available: " + gpu.getStockQuantity() + ").");
            }
            gpu.setStockQuantity(gpu.getStockQuantity() - order.getQuantity());
            gpuRepository.save(gpu);
        }

        order.setStatus(newStatus);
        orderRepository.save(order);
    }

    private String generateUniqueOrderCode() {
        String datePart = LocalDate.now().format(DATE_FMT);
        String code;
        do {
            StringBuilder suffix = new StringBuilder(6);
            for (int i = 0; i < 6; i++) {
                suffix.append(CODE_CHARS.charAt(RANDOM.nextInt(CODE_CHARS.length())));
            }
            code = "GPU-" + datePart + "-" + suffix;
        } while (orderRepository.existsByOrderCode(code));
        return code;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
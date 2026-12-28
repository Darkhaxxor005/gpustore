package com.example.gpustore.controller;

import com.example.gpustore.model.CustomerOrder;
import com.example.gpustore.service.OrderService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Locale;
import java.util.Optional;

@Controller
public class TrackOrderController {

    private final OrderService orderService;

    public TrackOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("/track")
    public String trackOrder(@RequestParam(required = false) String code, Model model) {
        if (code == null || code.isBlank()) {
            model.addAttribute("searched", false);
            return "track-order";
        }

        String normalizedCode = code.trim().toUpperCase(Locale.ROOT);
        model.addAttribute("searched", true);
        model.addAttribute("searchCode", normalizedCode);

        Optional<CustomerOrder> orderOpt = orderService.getByOrderCode(normalizedCode);
        if (orderOpt.isEmpty()) {
            model.addAttribute("notFound", true);
            return "track-order";
        }

        CustomerOrder order = orderOpt.get();
        int stepIndex = switch (order.getStatus()) {
            case PENDING -> 1;
            case CONFIRMED -> 2;
            case SHIPPED -> 3;
            case DELIVERED -> 4;
            case CANCELLED -> -1;
        };

        model.addAttribute("order", order);
        model.addAttribute("stepIndex", stepIndex);
        model.addAttribute("maskedPhone", maskPhone(order.getCustomerPhone()));
        return "track-order";
    }

    private String maskPhone(String phone) {
        if (phone == null || phone.length() <= 4) {
            return "****";
        }
        if (phone.length() <= 6) {
            return phone.substring(0, 2) + "****";
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 2);
    }
}
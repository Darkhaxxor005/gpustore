package com.example.gpustore.controller;

import com.example.gpustore.model.CustomerOrder;
import com.example.gpustore.model.OrderStatus;
import com.example.gpustore.service.OrderService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;

@Controller
@RequestMapping("/admin/orders")
public class AdminOrderController {

    private final OrderService orderService;

    public AdminOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public String listOrders(@RequestParam(required = false) String keyword,
                             @RequestParam(required = false) String status,
                             Model model) {
        OrderStatus parsedStatus = parseStatus(status);
        List<CustomerOrder> allOrders = orderService.getAllOrders();
        List<CustomerOrder> filteredOrders = orderService.filterOrders(keyword, parsedStatus);

        long pendingCount = allOrders.stream().filter(o -> o.getStatus() == OrderStatus.PENDING).count();
        long deliveredCount = allOrders.stream().filter(o -> o.getStatus() == OrderStatus.DELIVERED).count();
        BigDecimal totalRevenue = allOrders.stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED)
                .map(CustomerOrder::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        model.addAttribute("orders", filteredOrders);
        model.addAttribute("statuses", OrderStatus.values());
        model.addAttribute("keyword", keyword);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("totalOrders", allOrders.size());
        model.addAttribute("pendingCount", pendingCount);
        model.addAttribute("deliveredCount", deliveredCount);
        model.addAttribute("totalRevenue", totalRevenue);

        return "admin-orders";
    }

    @GetMapping("/{id}")
    public String orderDetail(@PathVariable Long id, Model model, RedirectAttributes ra) {
        return orderService.getById(id)
                .map(order -> {
                    model.addAttribute("order", order);
                    model.addAttribute("statuses", OrderStatus.values());
                    return "admin-order-detail";
                })
                .orElseGet(() -> {
                    ra.addFlashAttribute("error", "Order not found.");
                    return "redirect:/admin/orders";
                });
    }

    @PostMapping("/{id}/status")
    public String updateStatus(@PathVariable Long id,
                               @RequestParam OrderStatus status,
                               @RequestParam(defaultValue = "list") String from,
                               RedirectAttributes ra) {
        try {
            orderService.updateOrderStatus(id, status);
            ra.addFlashAttribute("message", "Updated order status to " + status.name() + ".");
        } catch (IllegalArgumentException | IllegalStateException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "detail".equals(from) ? "redirect:/admin/orders/" + id : "redirect:/admin/orders";
    }

    private OrderStatus parseStatus(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return OrderStatus.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
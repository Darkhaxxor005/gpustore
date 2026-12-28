package com.example.gpustore.controller;

import com.example.gpustore.model.CustomerOrder;
import com.example.gpustore.model.Gpu;
import com.example.gpustore.service.GpuService;
import com.example.gpustore.service.OrderService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.Optional;

@Controller
@RequestMapping("/order")
public class OrderController {

    private final GpuService gpuService;
    private final OrderService orderService;

    public OrderController(GpuService gpuService, OrderService orderService) {
        this.gpuService = gpuService;
        this.orderService = orderService;
    }

    @GetMapping("/{gpuId}")
    public String showOrderPage(
            @PathVariable Long gpuId,
            @RequestParam(defaultValue = "1") Integer quantity,
            @RequestParam(required = false) String fullName,
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String deliveryAddress,
            @RequestParam(required = false) String notes,
            Model model,
            RedirectAttributes ra) {

        Optional<Gpu> gpuOpt = gpuService.getGpuById(gpuId).filter(Gpu::isActive);
        if (gpuOpt.isEmpty()) {
            return "redirect:/";
        }

        Gpu gpu = gpuOpt.get();
        if (!gpu.isInStock()) {
            ra.addFlashAttribute("error", "Sorry, this GPU is currently out of stock.");
            return "redirect:/gpu/" + gpuId;
        }

        int safeQty = (quantity == null || quantity < 1) ? 1 : Math.min(quantity, gpu.getStockQuantity());
        BigDecimal totalPrice = gpu.getPrice().multiply(BigDecimal.valueOf(safeQty));

        model.addAttribute("gpu", gpu);
        model.addAttribute("quantity", safeQty);
        model.addAttribute("totalPrice", totalPrice);

        // Preserve any fields the user already typed when clicking "Update Total"
        model.addAttribute("fullName", fullName);
        model.addAttribute("phone", phone);
        model.addAttribute("email", email);
        model.addAttribute("city", city);
        model.addAttribute("deliveryAddress", deliveryAddress);
        model.addAttribute("notes", notes);

        return "order-page";
    }

    @PostMapping("/place")
    public String placeOrder(
            @RequestParam Long gpuId,
            @RequestParam Integer quantity,
            @RequestParam String fullName,
            @RequestParam String phone,
            @RequestParam(required = false) String email,
            @RequestParam String city,
            @RequestParam String deliveryAddress,
            @RequestParam(required = false) String notes,
            RedirectAttributes ra) {

        try {
            CustomerOrder order = orderService.placeOrder(
                    gpuId, quantity, fullName, phone, email, city, deliveryAddress, notes
            );
            return "redirect:/order/confirmation/" + order.getOrderCode();
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/order/" + gpuId;
        }
    }

    @GetMapping("/confirmation/{orderCode}")
    public String orderConfirmation(@PathVariable String orderCode, Model model) {
        return orderService.getByOrderCode(orderCode)
                .map(order -> {
                    model.addAttribute("order", order);
                    return "order-confirmation";
                })
                .orElse("redirect:/");
    }
}
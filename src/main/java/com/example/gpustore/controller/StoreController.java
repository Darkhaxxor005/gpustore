package com.example.gpustore.controller;

import com.example.gpustore.model.Gpu;
import com.example.gpustore.service.GpuService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.util.List;

@Controller
public class StoreController {

    private final GpuService gpuService;

    public StoreController(GpuService gpuService) {
        this.gpuService = gpuService;
    }

    @GetMapping("/")
    public String storefront(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) Integer minVram,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(defaultValue = "false") boolean inStockOnly,
            Model model) {

        List<Gpu> gpus = gpuService.filterStorefront(keyword, brand, minVram, maxPrice, inStockOnly);

        model.addAttribute("gpus", gpus);
        model.addAttribute("keyword", keyword);
        model.addAttribute("brand", brand);
        model.addAttribute("minVram", minVram);
        model.addAttribute("maxPrice", maxPrice);
        model.addAttribute("inStockOnly", inStockOnly);

        return "index";
    }

    @GetMapping("/gpu/{id}")
    public String gpuDetail(@PathVariable Long id, Model model) {
        return gpuService.getGpuById(id)
                .filter(Gpu::isActive)
                .map(gpu -> {
                    model.addAttribute("gpu", gpu);
                    return "gpu-detail";
                })
                .orElse("redirect:/");
    }
}
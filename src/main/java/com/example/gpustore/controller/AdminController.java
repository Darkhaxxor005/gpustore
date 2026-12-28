package com.example.gpustore.controller;

import com.example.gpustore.model.Gpu;
import com.example.gpustore.service.GpuService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final GpuService gpuService;

    public AdminController(GpuService gpuService) {
        this.gpuService = gpuService;
    }

    @GetMapping
    public String dashboard(Model model) {
        List<Gpu> gpus = gpuService.getAllGpus();
        long inStockCount = gpus.stream().filter(Gpu::isInStock).count();
        long outOfStockCount = gpus.size() - inStockCount;

        model.addAttribute("gpus", gpus);
        model.addAttribute("totalCount", gpus.size());
        model.addAttribute("inStockCount", inStockCount);
        model.addAttribute("outOfStockCount", outOfStockCount);
        return "admin-dashboard";
    }

    @GetMapping("/new")
    public String showCreateForm(Model model) {
        model.addAttribute("gpu", new Gpu());
        model.addAttribute("pageTitle", "Add New GPU");
        return "admin-gpu-form";
    }

    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable Long id, Model model, RedirectAttributes ra) {
        return gpuService.getGpuById(id)
                .map(gpu -> {
                    model.addAttribute("gpu", gpu);
                    model.addAttribute("pageTitle", "Edit GPU: " + gpu.getModelName());
                    return "admin-gpu-form";
                })
                .orElseGet(() -> {
                    ra.addFlashAttribute("error", "GPU not found.");
                    return "redirect:/admin";
                });
    }

    @PostMapping("/save")
    public String saveGpu(@ModelAttribute Gpu gpu,
                          @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
                          RedirectAttributes ra) {
        try {
            gpuService.saveGpuWithImage(gpu, imageFile);
            ra.addFlashAttribute("message", "Saved: " + gpu.getModelName());
        } catch (IOException e) {
            ra.addFlashAttribute("error", "Failed to upload image: " + e.getMessage());
        }
        return "redirect:/admin";
    }

    @PostMapping("/quick-update/{id}")
    public String quickUpdate(@PathVariable Long id,
                              @RequestParam BigDecimal price,
                              @RequestParam Integer stockQuantity,
                              RedirectAttributes ra) {
        gpuService.quickUpdatePriceAndStock(id, price, stockQuantity);
        ra.addFlashAttribute("message", "Updated price & stock for GPU #" + id);
        return "redirect:/admin";
    }

    @PostMapping("/delete/{id}")
    public String deleteGpu(@PathVariable Long id, RedirectAttributes ra) {
        gpuService.deleteGpu(id);
        ra.addFlashAttribute("message", "Deleted GPU #" + id);
        return "redirect:/admin";
    }
}
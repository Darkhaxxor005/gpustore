package com.example.gpustore.service;

import com.example.gpustore.model.Gpu;
import com.example.gpustore.repository.GpuRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
public class GpuService {

    private final GpuRepository gpuRepository;
    private final FileStorageService fileStorageService;

    public GpuService(GpuRepository gpuRepository, FileStorageService fileStorageService) {
        this.gpuRepository = gpuRepository;
        this.fileStorageService = fileStorageService;
    }

    public List<Gpu> getAllGpus() {
        return gpuRepository.findAll();
    }

    public List<Gpu> getActiveGpus() {
        return gpuRepository.findByActiveTrueOrderByPriceAsc();
    }

    public List<Gpu> filterStorefront(String keyword, String brand, Integer minVram,
                                      BigDecimal maxPrice, boolean inStockOnly) {
        return gpuRepository.filterCatalog(keyword, brand, minVram, maxPrice, inStockOnly);
    }

    public Optional<Gpu> getGpuById(Long id) {
        return gpuRepository.findById(id);
    }

    public Gpu saveGpuWithImage(Gpu gpu, MultipartFile imageFile) throws IOException {
        if (imageFile != null && !imageFile.isEmpty()) {
            // If editing an existing GPU and uploading a new image, delete the old one
            if (gpu.getId() != null) {
                gpuRepository.findById(gpu.getId())
                        .ifPresent(existing -> fileStorageService.deleteImage(existing.getImagePath()));
            }
            String savedPath = fileStorageService.saveImage(imageFile);
            gpu.setImagePath(savedPath);
        } else if (gpu.getId() != null) {
            // Keep the existing image if admin edited text fields without uploading a new photo
            gpuRepository.findById(gpu.getId())
                    .ifPresent(existing -> gpu.setImagePath(existing.getImagePath()));
        }
        return gpuRepository.save(gpu);
    }

    public void quickUpdatePriceAndStock(Long id, BigDecimal newPrice, Integer newStock) {
        gpuRepository.findById(id).ifPresent(gpu -> {
            if (newPrice != null && newPrice.compareTo(BigDecimal.ZERO) >= 0) {
                gpu.setPrice(newPrice);
            }
            if (newStock != null && newStock >= 0) {
                gpu.setStockQuantity(newStock);
            }
            gpuRepository.save(gpu);
        });
    }

    public void deleteGpu(Long id) {
        gpuRepository.findById(id).ifPresent(gpu -> {
            fileStorageService.deleteImage(gpu.getImagePath());
            gpuRepository.deleteById(id);
        });
    }
}
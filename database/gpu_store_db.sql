-- phpMyAdmin SQL Dump
-- version 5.2.3
-- https://www.phpmyadmin.net/
--
-- Host: 127.0.0.1
-- Generation Time: Dec 28, 2026 at 04:02 PM
-- Server version: 10.11.20-MariaDB
-- PHP Version: 8.6.1

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- Database: `gpu_store_db`
--

-- --------------------------------------------------------

--
-- Table structure for table `customer_orders`
--

CREATE TABLE `customer_orders` (
  `id` bigint(20) NOT NULL,
  `city` varchar(255) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `customer_email` varchar(255) DEFAULT NULL,
  `customer_name` varchar(255) NOT NULL,
  `customer_phone` varchar(40) NOT NULL,
  `delivery_address` varchar(500) NOT NULL,
  `gpu_brand` varchar(255) DEFAULT NULL,
  `gpu_id` bigint(20) DEFAULT NULL,
  `gpu_image_path` varchar(255) DEFAULT NULL,
  `gpu_model_name` varchar(255) NOT NULL,
  `notes` varchar(500) DEFAULT NULL,
  `order_code` varchar(32) NOT NULL,
  `payment_status` varchar(60) NOT NULL,
  `quantity` int(11) NOT NULL,
  `status` enum('CANCELLED','CONFIRMED','DELIVERED','PENDING','SHIPPED') NOT NULL,
  `total_price` decimal(12,2) NOT NULL,
  `unit_price` decimal(12,2) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_uca1400_ai_ci;

--
-- Dumping data for table `customer_orders`
--

INSERT INTO `customer_orders` (`id`, `city`, `created_at`, `customer_email`, `customer_name`, `customer_phone`, `delivery_address`, `gpu_brand`, `gpu_id`, `gpu_image_path`, `gpu_model_name`, `notes`, `order_code`, `payment_status`, `quantity`, `status`, `total_price`, `unit_price`) VALUES
(3, 'Dhaka', '2026-12-28 07:09:01.000000', 'indradas4863@gmail.com', 'Indra Das', '01611473025', '223/C,Bagbari,Gabtoli,Dhaka-1216', 'NVIDIA', 4, '/uploads/gpus/6704d732-20d9-469d-ad05-c2ca8bf1ffb8.jpg', 'MSI GeForce RTX 3060 Ventus 2X OC 12GB', 'Porsu din er pore diyen', 'GPU-20261228-C7JQVC', 'PENDING (Gateway Coming Soon)', 3, 'SHIPPED', 166500.00, 55500.00),
(6, 'Dhaka', '2026-12-28 13:23:12.000000', 'indradas4863@gmail.com', 'Indra Das', '01611473025', '223/C,Gabtoli,Mirpur,Dhaka-1216', 'NVIDIA', 8, '/uploads/gpus/46de9f28-9d63-4f16-9bf9-9c10644a6e26.webp', 'MSI GeForce RTX 5060 Ti 16G Shadow 2X OC Plus', 'Klk er vetor diben', 'GPU-20261228-AP7YQW', 'PENDING (Gateway Coming Soon)', 2, 'PENDING', 249800.00, 124900.00);

-- --------------------------------------------------------

--
-- Table structure for table `gpus`
--

CREATE TABLE `gpus` (
  `id` bigint(20) NOT NULL,
  `active` bit(1) NOT NULL,
  `best_for` varchar(255) DEFAULT NULL,
  `brand` varchar(255) DEFAULT NULL,
  `cooling_type` varchar(255) DEFAULT NULL,
  `description` varchar(1000) DEFAULT NULL,
  `display_outputs` varchar(255) DEFAULT NULL,
  `image_path` varchar(255) DEFAULT NULL,
  `key_features` varchar(255) DEFAULT NULL,
  `length_mm` int(11) DEFAULT NULL,
  `model_name` varchar(255) NOT NULL,
  `price` decimal(12,2) NOT NULL,
  `recommended_psu_watts` int(11) DEFAULT NULL,
  `stock_quantity` int(11) NOT NULL,
  `target_resolution` varchar(255) DEFAULT NULL,
  `vram_gb` int(11) DEFAULT NULL,
  `vram_type` varchar(255) DEFAULT NULL,
  `warranty_months` int(11) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_uca1400_ai_ci;

--
-- Dumping data for table `gpus`
--

INSERT INTO `gpus` (`id`, `active`, `best_for`, `brand`, `cooling_type`, `description`, `display_outputs`, `image_path`, `key_features`, `length_mm`, `model_name`, `price`, `recommended_psu_watts`, `stock_quantity`, `target_resolution`, `vram_gb`, `vram_type`, `warranty_months`) VALUES
(1, b'1', 'Entry 1080p Esports, AV1 Video Encoding, 4-Monitor Office Setups', 'Intel', 'Dual Fan', 'Most affordable modern card with full hardware AV1 video encoding and very low 350W PSU requirement.', '1x HDMI 2.0, 3x DisplayPort 2.0', '/uploads/gpus/28f8b652-e12f-44d2-9475-7c59714292d8.jpg', 'Intel XeSS, Ray Tracing, Hardware AV1 Encode & Decode, Supports up to 4 Displays', 222, 'GUNNIR Intel Arc A380 Photon 6G OC', 26300.00, 350, 12, '1080p', 6, 'GDDR6', 36),
(2, b'1', 'Budget 1080p Gaming, Tiny PC Cases, Pre-built PC Upgrades', 'NVIDIA', 'Dual Fan', 'Super short 162mm card with only 70W max power draw—ideal for upgrading older office or compact PCs with small PSUs.', '1x HDMI 2.1, 3x DisplayPort 1.4a', '/uploads/gpus/9ebbe1f2-0478-4579-bc66-a782ce13ded4.webp', 'NVIDIA DLSS, Ray Tracing, Ultra-Low 70W Max Power Draw, Quad Display', 162, 'ZOTAC GAMING GeForce RTX 3050 Twin Edge OC 6GB', 44000.00, 450, 7, '1080p', 6, 'GDDR6', 36),
(3, b'1', 'Value 1080p/1440p Gaming, Video Editing, AV1 Streaming', 'Intel', 'Triple Fan', 'Strong 12GB VRAM value under 60,000 BDT with great media codecs. Note its 315mm triple-fan length before buying for smaller cases.', '1x HDMI 2.1, 3x DisplayPort 2.1', '/uploads/gpus/b812529d-55a5-4a23-a1e9-1cf0a56d1fb5.jpg', 'Intel XeSS 2, Ray Tracing, Dual Hardware AV1 Codecs, Silent Fan Stop, ARGB', 315, 'MAXSUN Intel Arc B580 iCraft 12GB', 55000.00, 650, 7, '1440p', 12, 'GDDR6', 36),
(4, b'1', '1080p Gaming, Budget Blender 3D, Entry CUDA & Local AI Learning', 'NVIDIA', 'Dual Fan', 'Go-to budget pick for students and freelancers needing 12GB VRAM with NVIDIA CUDA support on a standard 550W PSU.', '1x HDMI 2.1, 3x DisplayPort 1.4a', '/uploads/gpus/6704d732-20d9-469d-ad05-c2ca8bf1ffb8.jpg', 'NVIDIA CUDA, DLSS, Ray Tracing, Standard 1x 8-pin Power Connector', 235, 'MSI GeForce RTX 3060 Ventus 2X OC 12GB', 55500.00, 550, 11, '1080p', 12, 'GDDR6', 36),
(5, b'1', 'High-FPS 1080p Esports, Modern 1080p AAA Gaming, Micro-ATX / ITX Builds', 'NVIDIA', 'Dual Fan', 'Very compact 197mm card using a standard 8-pin cable and 550W PSU. Great for 1080p high-refresh monitors, though 8GB VRAM limits heavy 1440p textures.', '1x HDMI 2.1b, 3x DisplayPort 2.1b', '/uploads/gpus/5adeff92-45a2-438a-999e-2bcf9f9683a2.webp', 'DLSS 4, NVIDIA Reflex, Ray Tracing, Fast GDDR7 Memory, Standard 1x 8-pin Power', 197, 'MSI GeForce RTX 5060 8G Ventus 2X OC', 74500.00, 550, 10, '1080p', 8, 'GDDR7', 36),
(6, b'1', '1440p Gaming, Texture-Heavy Modern AAA Games, Low-PSU Upgrades', 'AMD', 'Dual Fan', 'Sweet-spot 16GB card for 1440p that runs on just a 450W PSU and fits mid-sized cases easily. Note it has 2x HDMI and 1x DisplayPort.', '2x HDMI, 1x DisplayPort 2.1a', '/uploads/gpus/2a947d85-7086-4618-85f4-e2344fac3770.webp', 'AMD FSR 4 AI Upscaling, Ray Tracing, AV1 Encode/Decode, Standard 1x 8-pin Power', 240, 'Sapphire Pulse AMD Radeon RX 9060 XT Gaming OC 16GB', 88900.00, 450, 5, '1440p', 16, 'GDDR6', 24),
(7, b'1', '1440p Ultra Gaming, Entry 4K Gaming, High-Refresh AAA Gaming', 'AMD', 'Triple Fan', 'Best raw gaming performance per Taka for 1440p Ultra and 4K. Uses standard 2x 8-pin cables, but check for 327mm case length and an 800W PSU.', '1x HDMI 2.1b, 3x DisplayPort 2.1a', '/uploads/gpus/09168d78-e040-4d18-9945-d1417538bb6c.webp', 'AMD FSR 4, Hardware Ray Tracing, HYPR-RX, Anti-Lag 2, Standard 2x 8-pin Power', 327, 'PowerColor Hellhound AMD Radeon RX 9070 XT 16GB', 113000.00, 800, 4, '4K', 16, 'GDDR6', 24),
(8, b'1', '1440p Ultra Gaming, Video Editing, Blender 3D, Local AI Models', 'NVIDIA', 'Dual Fan', 'Compact 226mm card packing 16GB GDDR7 and NVIDIA CUDA—ideal for creators and gamers who want 16GB VRAM without needing a huge case or 750W+ PSU.', '1x HDMI 2.1b, 3x DisplayPort 2.1b', '/uploads/gpus/46de9f28-9d63-4f16-9bf9-9c10644a6e26.webp', 'DLSS 4, NVIDIA Reflex 2, Ray Tracing, 16GB GDDR7, Standard 1x 8-pin Power', 226, 'MSI GeForce RTX 5060 Ti 16G Shadow 2X OC Plus', 124900.00, 600, 4, '1440p', 16, 'GDDR7', 36),
(9, b'1', 'High-Refresh 1440p Gaming, Ray-Traced AAA Titles, 4K with DLSS, Creative Work', 'NVIDIA', 'Dual Fan', 'Stronger raw speed and ray tracing than the 5060 Ti in a compact 231mm dual-fan body, though it has 12GB VRAM instead of 16GB and uses a 16-pin power connector.', '1x HDMI 2.1b, 3x DisplayPort 2.1a', '/uploads/gpus/83984e1f-44d0-48c6-a1c8-96da7b555b7b.webp', 'DLSS 4, Full Ray Tracing, NVIDIA Reflex 2, 1x 16-pin (12VHPWR) Power', 231, 'MSI GeForce RTX 5070 12G Shadow 2X OC', 133900.00, 650, 5, '1440p', 12, 'GDDR7', 36),
(10, b'1', '4K Ultra Path-Traced Gaming, Heavy Local LLMs & AI Training, Professional 3D Workstations', 'NVIDIA', 'Triple Fan', 'Ultimate 32GB workstation and 4K flagship. Requires a large PC case (348mm clearance) and a high-quality 1000W+ PSU.', '2x HDMI 2.1b, 3x DisplayPort 2.1b', '/uploads/gpus/b5d6cece-0480-4173-9922-ce9f422a10a4.webp', 'DLSS Multi Frame Generation, Full Path Tracing, 32GB GDDR7, 1x 16-pin Power Connector', 348, 'ASUS TUF Gaming GeForce RTX 5090 OC Edition 32GB', 543000.00, 1000, 0, '4K', 32, 'GDDR7', 36),
(11, b'1', '4K Ultra Gaming, Quiet Low-Temp Builds, Local AI & LLMs, Heavy Blender 3D Rendering', 'NVIDIA', 'Liquid Cooled', 'Quiet, cool-running 24GB liquid-cooled flagship—ideal in-stock alternative while the RTX 5090 is out of stock. Card body is 280mm, but your PC case must also have a free 240mm radiator mount. 850W PSU is the manufacturer minimum (1000W recommended for headroom).', '1x HDMI 2.1a, 3x DisplayPort 1.4a', '/uploads/gpus/fbcef8a7-9f35-4b60-a4d2-d5e5f9c6eaad.png', '240mm AIO Liquid Cooler, DLSS 3.5, Ray Tracing, Dual AV1 Encoding, Compact 2-Slot Card Body, 1x 16-pin (12VHPWR) Power', 280, 'MSI GeForce RTX 4090 SUPRIM LIQUID X 24G', 285000.00, 850, 1, '4K', 24, 'GDDR6X', 36),
(12, b'1', 'Sapphire TOXIC AMD Radeon RX 6950 XT Limited Edition 16GB', 'AMD', 'Liquid Cooled', 'Factory 360mm AIO water-cooled AMD card designed for low temps and quiet heavy gaming. Card length is 270mm, but verify your PC case fits a 360mm radiator and your 850W PSU provides 2x 8-pin + 1x 6-pin connectors. Older RDNA 2 card—strong raster value, though newer RX 9000 cards add FSR 4 and hardware AV1 encoding.', '1x HDMI 2.1, 3x DisplayPort 1.4', '/uploads/gpus/16591282-847c-412e-98e1-512be882d9e8.jpg', '360mm AIO Liquid Cooler, AMD FSR 3, Hardware Ray Tracing, AV1 Decode (no hardware AV1 encode), 2x 8-pin + 1x 6-pin Power', 270, 'Sapphire TOXIC AMD Radeon RX 6950 XT Limited Edition 16GB', 98000.00, 850, 2, '4K', 16, 'GDDR6', 24);

--
-- Indexes for dumped tables
--

--
-- Indexes for table `customer_orders`
--
ALTER TABLE `customer_orders`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `UKdso1x7x3ume0bd5pdr5cqshxb` (`order_code`);

--
-- Indexes for table `gpus`
--
ALTER TABLE `gpus`
  ADD PRIMARY KEY (`id`);

--
-- AUTO_INCREMENT for dumped tables
--

--
-- AUTO_INCREMENT for table `customer_orders`
--
ALTER TABLE `customer_orders`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=7;

--
-- AUTO_INCREMENT for table `gpus`
--
ALTER TABLE `gpus`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=13;
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;

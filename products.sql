-- phpMyAdmin SQL Dump
-- version 5.2.1
-- https://www.phpmyadmin.net/
--
-- Host: 127.0.0.1
-- Generation Time: Oct 31, 2025 at 04:05 AM
-- Server version: 10.4.32-MariaDB
-- PHP Version: 8.2.12

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- Database: `webloa`
--

-- --------------------------------------------------------

--
-- Table structure for table `products`
--

CREATE TABLE `products` (
  `id` int(11) NOT NULL,
  `name` varchar(255) NOT NULL,
  `brand` varchar(50) NOT NULL,
  `category` varchar(50) NOT NULL,
  `price` int(11) NOT NULL,
  `power` varchar(20) NOT NULL,
  `image_url` varchar(255) NOT NULL,
  `sales_count` int(11) DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE=utf8_unicode_ci;

--
-- Dumping data for table `products`
--

INSERT INTO `products` (`id`, `name`, `brand`, `category`, `price`, `power`, `image_url`, `sales_count`) VALUES
(1, 'Loa Harman Kardon Aura Studio 4', 'Harman Kardon', 'Loa Bluetooth', 7990000, 'N/A', 'images/product-1.webp', 124),
(2, 'Loa JBL EON ONE Compact', 'JBL', 'Loa Kéo', 19500000, 'N/A', 'images/product-2.webp', 16),
(3, 'Loa JBL Authentics 300', 'JBL', 'Loa Bluetooth', 8990000, '100W', 'images/product-3.webp', 80),
(4, 'Loa Bose Portable Smart Speaker', 'Bose', 'Loa Bluetooth', 10500000, 'N/A', 'images/product-4.webp', 101),
(5, 'Loa Denon Home 350', 'Denon', 'Loa Wi-Fi', 15990000, 'N/A', 'images/product-5.webp', 9),
(6, 'Loa Harman Kardon Go+Play', 'Harman Kardon', 'Loa Bluetooth', 7500000, 'N/A', 'images/product-6.webp', 50),
(7, 'Tai Nghe Sony WH-1000XM5', 'Sony', 'Tai Nghe', 7500000, 'N/A', 'images/product-7.webp', 24),
(8, 'Loa Bluetooth Mini Sony SRS-XB13', 'Sony', 'Loa Bluetooth', 1290000, 'N/A', 'images/product-8.webp', 15),
(9, 'Tai Nghe Không Dây Apple AirPods Pro (2nd Gen)', 'Apple', 'Tai Nghe', 6790000, 'N/A', 'images/product-9.webp', 22),
(10, 'Loa Kéo Karaoke Nanomax S-1000', 'Nanomax', 'Loa Kéo', 4500000, '450W', 'images/product-10.webp', 8),
(11, 'Loa Máy Tính Logitech Z623', 'Logitech', 'Loa Máy tính', 2850000, '200W RMS', 'images/product-11.webp', 15),
(12, 'Tai Nghe Chụp Tai Bose QuietComfort Ultra', 'Bose', 'Tai Nghe', 12500000, 'N/A', 'images/product-12.webp', 6),
(13, 'Loa Bluetooth JBL Flip 6', 'JBL', 'Loa Bluetooth', 3190000, 'N/A', 'images/product-13.webp', 3),
(14, 'Loa Denon Home 250', 'Denon', 'Loa Wi-Fi', 9900000, 'N/A', 'images/product-14.webp', 11),
(15, 'Loa Kéo Acnos CS450', 'Acnos', 'Loa Kéo', 7890000, '150W RMS', 'images/product-15.webp', 5);

--
-- Indexes for dumped tables
--

--
-- Indexes for table `products`
--
ALTER TABLE `products`
  ADD PRIMARY KEY (`id`);

--
-- AUTO_INCREMENT for dumped tables
--

--
-- AUTO_INCREMENT for table `products`
--
ALTER TABLE `products`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=16;
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;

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
(1, 'Loa Harman Kardon Aura Studio 4', 'Harman Kardon', 'Loa Bluetooth', 7990000, '150W', 'images/anh1.jpg', 124),
(2, 'Loa JBL EON ONE Compact', 'JBL', 'Loa Kéo', 19500000, '120W', 'images/anh2.jpg', 16),
(3, 'Loa JBL Authentics 300', 'JBL', 'Loa Bluetooth', 8990000, '100W', 'images/anh3.jpg', 80),
(4, 'Loa Bose Portable Smart Speaker', 'Bose', 'Loa Bluetooth', 10500000, '70W', 'images/anh4.jpg', 101),
(5, 'Loa Denon Home 350', 'Denon', 'Loa Máy tính', 15990000, '150W', 'images/anh5.jpg', 9),
(6, 'Loa Harman Kardon Go+Play', 'Harman Kardon', 'Loa Bluetooth', 7500000, '100W', 'images/anh6.jpg', 50),
(7, 'Tai Nghe Sony WH-1000XM5', 'Sony', 'Tai Nghe', 7500000, '50W', 'images/anh7.jpg', 24),
(8, 'Loa Bluetooth Mini Sony SRS-XB13', 'Sony', 'Loa Bluetooth', 1290000, '5W', 'images/anh8.jpg', 15),
(9, 'Tai Nghe Không Dây Apple AirPods Pro (2nd Gen)', 'Apple', 'Tai Nghe', 6790000, 'N/A', 'images/anh9.jpg', 22),
(10, 'Loa Kéo Karaoke Nanomax S-1000', 'Nanomax', 'Loa Kéo', 4500000, '350W', 'images/anh10.jpg', 8),
(11, 'Loa Máy Tính Logitech Z623', 'Logitech', 'Loa Máy tính', 2850000, '200W', 'images/anh11.jpg', 15),
(12, 'Tai Nghe Chụp Tai Bose QuietComfort Ultra', 'Bose', 'Tai Nghe', 12500000, 'N/A', 'images/anh12.jpg', 6),
(13, 'Loa Bluetooth JBL Flip 6', 'JBL', 'Loa Bluetooth', 3190000, '30W', 'images/anh13.jpg', 3),
(14, 'Loa Denon Home 250', 'Denon', 'Loa Máy tính', 9900000, '80W', 'images/anh14.jpg', 11),
(15, 'Loa Kéo Acnos CS450', 'Acnos', 'Loa Kéo', 7890000, '250W', 'images/anh15.jpg', 5);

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

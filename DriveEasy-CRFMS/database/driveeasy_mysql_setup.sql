-- DriveEasy Rentals - Car Rental & Fleet Management System (CRFMS)
-- Run this in MySQL Workbench if you want to pre-create the database manually.
-- Note: Spring Boot is also configured with createDatabaseIfNotExist=true and Hibernate ddl-auto=update,
-- and DataInitializer.java automatically populates all 8 branches, 5 roles, 12 vehicles, and demo data on startup!

CREATE DATABASE IF NOT EXISTS driveeasy_crfms
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE driveeasy_crfms;

package org.delcom.ifs25023springbootagristock.domain.entity;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Item katalog benih, pupuk, pestisida, atau perlengkapan pertanian beserta stoknya. */
public class AgriInput implements Serializable {
    private static final long serialVersionUID = 1L;

    private Integer id;
    private String name;
    private String category;
    private String unit;
    private int stock;
    private int minStock;
    private LocalDate expiryDate;
    private String imagePath;
    private LocalDateTime updatedAt;

    public AgriInput() {
    }

    public AgriInput(Integer id, String name, String category, String unit, int stock, int minStock,
                     LocalDate expiryDate, String imagePath, LocalDateTime updatedAt) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.unit = unit;
        this.stock = stock;
        this.minStock = minStock;
        this.expiryDate = expiryDate;
        this.imagePath = imagePath;
        this.updatedAt = updatedAt;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public int getStock() {
        return stock;
    }

    public void setStock(int stock) {
        this.stock = stock;
    }

    public int getMinStock() {
        return minStock;
    }

    public void setMinStock(int minStock) {
        this.minStock = minStock;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(LocalDate expiryDate) {
        this.expiryDate = expiryDate;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    /** Stok menipis: stok sudah sama dengan atau di bawah stok minimum. */
    public boolean isLowStock() {
        return stock <= minStock;
    }

    /**
     * Mendekati kedaluwarsa: punya tanggal kedaluwarsa dan jatuh tempo paling lambat {@code days} hari
     * dari {@code today} (item yang sudah lewat tanggalnya juga termasuk).
     */
    public boolean isNearExpiry(LocalDate today, int days) {
        return expiryDate != null && !expiryDate.isAfter(today.plusDays(days));
    }
}

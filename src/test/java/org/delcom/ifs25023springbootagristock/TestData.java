package org.delcom.ifs25023springbootagristock;

import org.delcom.ifs25023springbootagristock.domain.entity.AgriInput;
import org.delcom.ifs25023springbootagristock.domain.entity.AgriMovement;
import org.delcom.ifs25023springbootagristock.domain.entity.MovementType;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Pembuat data uji lengkap (semua field) agar entity produksi tidak perlu konstruktor berparameter banyak. */
public final class TestData {

    private TestData() {
    }

    @SuppressWarnings("java:S107") // pembuat data uji sengaja memuat semua field
    public static AgriInput agriInput(Integer id, String name, String category, String unit, int stock,
                                      int minStock, LocalDate expiryDate, String imagePath,
                                      LocalDateTime updatedAt) {
        AgriInput input = new AgriInput();
        input.setId(id);
        input.setName(name);
        input.setCategory(category);
        input.setUnit(unit);
        input.setStock(stock);
        input.setMinStock(minStock);
        input.setExpiryDate(expiryDate);
        input.setImagePath(imagePath);
        input.setUpdatedAt(updatedAt);
        return input;
    }

    @SuppressWarnings("java:S107") // pembuat data uji sengaja memuat semua field
    public static AgriMovement agriMovement(Integer id, int agriInputId, int userId, MovementType type,
                                            int quantity, String note, String proofPath,
                                            LocalDateTime createdAt) {
        AgriMovement movement = new AgriMovement();
        movement.setId(id);
        movement.setAgriInputId(agriInputId);
        movement.setUserId(userId);
        movement.setType(type);
        movement.setQuantity(quantity);
        movement.setNote(note);
        movement.setProofPath(proofPath);
        movement.setCreatedAt(createdAt);
        return movement;
    }
}
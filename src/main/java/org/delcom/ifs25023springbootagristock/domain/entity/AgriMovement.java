package org.delcom.ifs25023springbootagristock.domain.entity;

import java.io.Serializable;
import java.time.LocalDateTime;

/** Satu catatan pergerakan stok (IN / OUT) atas sebuah item katalog oleh seorang pengguna. */
public class AgriMovement implements Serializable {
    private static final long serialVersionUID = 1L;

    private Integer id;
    private int agriInputId;
    private int userId;
    private MovementType type;
    private int quantity;
    private String note;
    private String proofPath;
    private LocalDateTime createdAt;

    public AgriMovement() {
        // Konstruktor kosong untuk serialisasi dan pemetaan repository.
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public int getAgriInputId() {
        return agriInputId;
    }

    public void setAgriInputId(int agriInputId) {
        this.agriInputId = agriInputId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public MovementType getType() {
        return type;
    }

    public void setType(MovementType type) {
        this.type = type;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public String getProofPath() {
        return proofPath;
    }

    public void setProofPath(String proofPath) {
        this.proofPath = proofPath;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    /** Pengaruh pergerakan ini terhadap stok item (positif untuk IN, negatif untuk OUT). */
    public int signedQuantity() {
        return type.signedQuantity(quantity);
    }
}

package org.delcom.ifs25023springbootagristock.domain.entity;

/** Jenis pergerakan stok: masuk (restock) atau keluar (distribusi / pemakaian). */
public enum MovementType {
    IN("Stok Masuk", 1),
    OUT("Stok Keluar", -1);

    private final String label;
    private final int sign;

    MovementType(String label, int sign) {
        this.label = label;
        this.sign = sign;
    }

    public String getLabel() {
        return label;
    }

    /** Pengaruh jumlah terhadap stok: positif untuk IN, negatif untuk OUT. */
    public int signedQuantity(int quantity) {
        return sign * quantity;
    }
}

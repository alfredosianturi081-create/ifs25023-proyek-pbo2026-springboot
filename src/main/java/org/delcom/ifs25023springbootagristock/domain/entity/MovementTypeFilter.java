package org.delcom.ifs25023springbootagristock.domain.entity;

/** Filter tipe pergerakan pada riwayat: semua, hanya IN, atau hanya OUT. */
public enum MovementTypeFilter {
    ALL("Semua tipe"),
    IN("Stok Masuk (IN)"),
    OUT("Stok Keluar (OUT)");

    private final String label;

    MovementTypeFilter(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** true bila pergerakan lolos filter ini. */
    public boolean matches(AgriMovement movement) {
        return this == ALL || movement.getType().name().equals(name());
    }
}

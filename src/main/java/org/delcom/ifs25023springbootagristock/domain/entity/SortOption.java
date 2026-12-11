package org.delcom.ifs25023springbootagristock.domain.entity;

import java.util.Comparator;

/** Opsi pengurutan riwayat pergerakan stok; setiap opsi membawa Comparator. Default: NEWEST_FIRST. */
public enum SortOption {
    NEWEST_FIRST("Terbaru dulu",
            Comparator.comparing(AgriMovement::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(AgriMovement::getId, Comparator.nullsLast(Comparator.reverseOrder()))),
    OLDEST_FIRST("Terlama dulu",
            Comparator.comparing(AgriMovement::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(AgriMovement::getId, Comparator.nullsLast(Comparator.naturalOrder()))),
    QUANTITY_DESC("Jumlah terbanyak",
            Comparator.comparingInt(AgriMovement::getQuantity).reversed()),
    QUANTITY_ASC("Jumlah tersedikit",
            Comparator.comparingInt(AgriMovement::getQuantity)),
    IN_FIRST("Stok masuk dulu",
            Comparator.comparing((AgriMovement m) -> m.getType() != MovementType.IN)
                    .thenComparing(Comparator.comparingInt(AgriMovement::getQuantity).reversed())),
    OUT_FIRST("Stok keluar dulu",
            Comparator.comparing((AgriMovement m) -> m.getType() != MovementType.OUT)
                    .thenComparing(Comparator.comparingInt(AgriMovement::getQuantity).reversed()));

    private final String label;
    private final Comparator<AgriMovement> comparator;

    SortOption(String label, Comparator<AgriMovement> comparator) {
        this.label = label;
        this.comparator = comparator;
    }

    public String getLabel() {
        return label;
    }

    public Comparator<AgriMovement> getComparator() {
        return comparator;
    }
}

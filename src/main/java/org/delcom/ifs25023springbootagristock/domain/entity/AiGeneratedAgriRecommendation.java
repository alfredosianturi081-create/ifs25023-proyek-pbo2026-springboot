package org.delcom.ifs25023springbootagristock.domain.entity;

/** Rekomendasi pengadaan dari AI sebelum diterapkan ke katalog. */
public record AiGeneratedAgriRecommendation(String name, String category, String unit,
                                            int suggestedQuantity, String reason) {
}

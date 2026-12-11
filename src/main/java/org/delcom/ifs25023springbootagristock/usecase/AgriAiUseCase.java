package org.delcom.ifs25023springbootagristock.usecase;

import org.delcom.ifs25023springbootagristock.domain.entity.AgriInput;
import org.delcom.ifs25023springbootagristock.domain.entity.AiGeneratedAgriRecommendation;
import org.delcom.ifs25023springbootagristock.domain.entity.MovementType;
import org.delcom.ifs25023springbootagristock.domain.exception.DomainException;
import org.delcom.ifs25023springbootagristock.domain.exception.ValidationException;
import org.delcom.ifs25023springbootagristock.domain.repository.IAgriAiService;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/** Proses bisnis AI: rekomendasi pengadaan dari prompt, lalu terapkan hasil yang sudah di-preview. */
public class AgriAiUseCase {
    static final int MAX_PROMPT_LENGTH = 2000;
    static final int MAX_GENERATED = 20;
    static final int MAX_CONTEXT_ITEMS = 50;
    static final int DEFAULT_MIN_STOCK = 5;

    /** Hasil penerapan: berapa item di-restock dan berapa item katalog baru dibuat. */
    public record ApplyResult(int restocked, int created) {
    }

    private final IAgriAiService aiService;
    private final AgriStockUseCase stockUseCase;

    public AgriAiUseCase(IAgriAiService aiService, AgriStockUseCase stockUseCase) {
        this.aiService = aiService;
        this.stockUseCase = stockUseCase;
    }

    /** Meminta AI membuat rekomendasi (dengan konteks stok saat ini). Item tidak valid dibuang. */
    public List<AiGeneratedAgriRecommendation> generateRecommendations(String prompt) throws DomainException {
        String clean = Objects.toString(prompt, "").trim();
        if (clean.isEmpty()) {
            throw new ValidationException("Prompt tidak boleh kosong");
        }
        if (clean.length() > MAX_PROMPT_LENGTH) {
            throw new ValidationException("Prompt maksimal " + MAX_PROMPT_LENGTH + " karakter");
        }
        List<AiGeneratedAgriRecommendation> result = new ArrayList<>();
        for (AiGeneratedAgriRecommendation item : aiService.generateRecommendations(withContext(clean))) {
            if (isValid(item) && result.size() < MAX_GENERATED) {
                result.add(item);
            }
        }
        if (result.isEmpty()) {
            throw new ValidationException("AI tidak menghasilkan rekomendasi yang valid. Coba perjelas prompt kamu");
        }
        return result;
    }

    /**
     * Menerapkan rekomendasi (semua-atau-tidak-sama-sekali pada validasi): item yang namanya sudah ada di katalog
     * di-restock (pergerakan IN), selain itu dibuat sebagai item katalog baru lalu dicatat IN.
     */
    public ApplyResult applyRecommendations(int userId, List<AiGeneratedAgriRecommendation> items)
            throws DomainException {
        if (items == null || items.isEmpty()) {
            throw new ValidationException("Tidak ada rekomendasi AI untuk diterapkan");
        }
        for (AiGeneratedAgriRecommendation item : items) {
            if (!isValid(item)) {
                throw new ValidationException("Ada rekomendasi AI yang tidak valid");
            }
        }
        int restocked = 0;
        int created = 0;
        for (AiGeneratedAgriRecommendation item : items) {
            Optional<AgriInput> existing = stockUseCase.findInputByName(item.name());
            AgriInput target;
            if (existing.isPresent()) {
                target = existing.get();
                restocked++;
            } else {
                target = createFrom(item);
                created++;
            }
            stockUseCase.recordMovement(userId, target.getId(), MovementType.IN, item.suggestedQuantity(),
                    "Rekomendasi AI: " + Objects.toString(item.reason(), "-"), null);
        }
        return new ApplyResult(restocked, created);
    }

    private AgriInput createFrom(AiGeneratedAgriRecommendation item) throws ValidationException {
        return stockUseCase.addInput(item.name(), item.category(), item.unit(), 0, DEFAULT_MIN_STOCK, null, null);
    }

    private String withContext(String prompt) {
        String inventory = stockUseCase.listInputs(null).stream()
                .limit(MAX_CONTEXT_ITEMS)
                .map(i -> "- " + i.getName() + " | " + i.getCategory() + " | satuan " + i.getUnit()
                        + " | stok " + i.getStock() + " | minimum " + i.getMinStock()
                        + " | kedaluwarsa " + Objects.toString(i.getExpiryDate(), "-"))
                .collect(Collectors.joining("\n"));
        return prompt + "\n\nData stok saat ini:\n" + inventory;
    }

    private static boolean isValid(AiGeneratedAgriRecommendation item) {
        return item != null
                && notBlankWithin(item.name(), 200)
                && notBlankWithin(item.category(), 100)
                && notBlankWithin(item.unit(), 50)
                && item.suggestedQuantity() > 0
                && item.suggestedQuantity() <= AgriStockUseCase.MAX_STOCK;
    }

    private static boolean notBlankWithin(String value, int max) {
        return value != null && !value.isBlank() && value.trim().length() <= max;
    }
}

package org.delcom.ifs25023springbootagristock.usecase;

import org.delcom.ifs25023springbootagristock.adapter.ai.InMemoryAgriAiService;
import org.delcom.ifs25023springbootagristock.adapter.repository.AgriInputRepository;
import org.delcom.ifs25023springbootagristock.adapter.repository.AgriMovementRepository;
import org.delcom.ifs25023springbootagristock.domain.entity.AgriInput;
import org.delcom.ifs25023springbootagristock.domain.entity.AgriMovement;
import org.delcom.ifs25023springbootagristock.domain.entity.AiGeneratedAgriRecommendation;
import org.delcom.ifs25023springbootagristock.domain.entity.MovementType;
import org.delcom.ifs25023springbootagristock.domain.exception.DomainException;
import org.delcom.ifs25023springbootagristock.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AgriAiUseCaseTest {

    private AgriInputRepository inputs;
    private AgriMovementRepository movements;
    private AgriStockUseCase stock;

    @BeforeEach
    void setUp() {
        inputs = new AgriInputRepository();
        movements = new AgriMovementRepository();
        stock = new AgriStockUseCase(inputs, movements, Clock.systemDefaultZone());
    }

    private static AiGeneratedAgriRecommendation rec(String name, int qty) {
        return new AiGeneratedAgriRecommendation(name, "Pupuk", "karung", qty, "alasan");
    }

    private AgriAiUseCase useCase(InMemoryAgriAiService ai) {
        return new AgriAiUseCase(ai, stock);
    }

    @Test
    void generateRejectsBadPrompts() {
        AgriAiUseCase useCase = useCase(new InMemoryAgriAiService());
        assertThrows(ValidationException.class, () -> useCase.generateRecommendations(null));
        assertThrows(ValidationException.class, () -> useCase.generateRecommendations("   "));
        assertThrows(ValidationException.class,
                () -> useCase.generateRecommendations("x".repeat(AgriAiUseCase.MAX_PROMPT_LENGTH + 1)));
    }

    @Test
    void generateSendsTrimmedPromptWithCurrentStockContext() throws Exception {
        stock.seedSampleInputsIfEmpty();
        InMemoryAgriAiService ai = new InMemoryAgriAiService();
        List<AiGeneratedAgriRecommendation> result = useCase(ai).generateRecommendations("  stok menipis  ");
        assertEquals(2, result.size());
        assertTrue(ai.getLastPrompt().startsWith("stok menipis\n\nData stok saat ini:\n"));
        assertTrue(ai.getLastPrompt().contains("Benih Padi Inpari 32 | Benih | satuan sak | stok 3 | minimum 5"));
        assertTrue(ai.getLastPrompt().contains("Mulsa Plastik Hitam Perak | Perlengkapan | satuan roll | stok 15 | minimum 5 | kedaluwarsa -"));
        assertEquals(2, useCase(new InMemoryAgriAiService())
                .generateRecommendations("x".repeat(AgriAiUseCase.MAX_PROMPT_LENGTH)).size());
    }

    @Test
    void generateWorksWithEmptyCatalog() throws Exception {
        InMemoryAgriAiService ai = new InMemoryAgriAiService();
        useCase(ai).generateRecommendations("halo");
        assertTrue(ai.getLastPrompt().endsWith("Data stok saat ini:\n"));
    }

    @Test
    void generateDropsInvalidItemsAndCapsTheCount() throws Exception {
        InMemoryAgriAiService ai = new InMemoryAgriAiService(Arrays.asList(
                null,
                new AiGeneratedAgriRecommendation(null, "K", "u", 1, "r"),
                new AiGeneratedAgriRecommendation("  ", "K", "u", 1, "r"),
                new AiGeneratedAgriRecommendation("n".repeat(201), "K", "u", 1, "r"),
                new AiGeneratedAgriRecommendation("n", null, "u", 1, "r"),
                new AiGeneratedAgriRecommendation("n", "k".repeat(101), "u", 1, "r"),
                new AiGeneratedAgriRecommendation("n", "K", null, 1, "r"),
                new AiGeneratedAgriRecommendation("n", "K", "u".repeat(51), 1, "r"),
                new AiGeneratedAgriRecommendation("n", "K", "u", 0, "r"),
                new AiGeneratedAgriRecommendation("n", "K", "u", -3, "r"),
                new AiGeneratedAgriRecommendation("n", "K", "u", AgriStockUseCase.MAX_STOCK + 1, "r"),
                rec("sah", 10)));
        assertEquals(List.of(rec("sah", 10)), useCase(ai).generateRecommendations("x"));

        List<AiGeneratedAgriRecommendation> many = new ArrayList<>();
        for (int i = 1; i <= AgriAiUseCase.MAX_GENERATED + 5; i++) {
            many.add(rec("item" + i, i));
        }
        assertEquals(AgriAiUseCase.MAX_GENERATED,
                useCase(new InMemoryAgriAiService(many)).generateRecommendations("x").size());
    }

    @Test
    void generateFailsWhenNothingIsValid() {
        assertThrows(ValidationException.class,
                () -> useCase(new InMemoryAgriAiService(List.of())).generateRecommendations("x"));
        assertThrows(ValidationException.class,
                () -> useCase(new InMemoryAgriAiService(List.of(rec("nol", 0)))).generateRecommendations("x"));
    }

    @Test
    void generatePropagatesPortFailure() {
        AgriAiUseCase failing = new AgriAiUseCase(prompt -> {
            throw new DomainException("AI mati");
        }, stock);
        assertEquals("AI mati", assertThrows(DomainException.class, () -> failing.generateRecommendations("x")).getMessage());
    }

    @Test
    void applyRestocksExistingAndCreatesNewItems() throws Exception {
        AgriInput padi = stock.addInput("Benih Padi Inpari 32", "Benih", "sak", 3, 5, null, null);
        AgriAiUseCase useCase = useCase(new InMemoryAgriAiService());

        AgriAiUseCase.ApplyResult result = useCase.applyRecommendations(9, List.of(
                new AiGeneratedAgriRecommendation(" benih padi inpari 32 ", "Benih", "sak", 10, "Sisa 3 sak"),
                new AiGeneratedAgriRecommendation("Pupuk Urea", "Pupuk", "karung", 20, null)));

        assertEquals(new AgriAiUseCase.ApplyResult(1, 1), result);
        assertEquals(1, result.restocked());
        assertEquals(1, result.created());
        assertEquals(13, stock.getInput(padi.getId()).getStock());
        AgriInput urea = stock.findInputByName("Pupuk Urea").orElseThrow();
        assertEquals(20, urea.getStock());
        assertEquals("karung", urea.getUnit());
        assertEquals(AgriAiUseCase.DEFAULT_MIN_STOCK, urea.getMinStock());

        List<AgriMovement> history = movements.findByUserId(9);
        assertEquals(2, history.size());
        assertEquals(MovementType.IN, history.get(0).getType());
        assertEquals("Rekomendasi AI: Sisa 3 sak", history.get(0).getNote());
        assertEquals("Rekomendasi AI: -", history.get(1).getNote());
    }

    @Test
    void applyValidatesBeforeChangingAnything() {
        AgriAiUseCase useCase = useCase(new InMemoryAgriAiService());
        assertThrows(ValidationException.class, () -> useCase.applyRecommendations(1, null));
        assertThrows(ValidationException.class, () -> useCase.applyRecommendations(1, List.of()));
        assertThrows(ValidationException.class,
                () -> useCase.applyRecommendations(1, List.of(rec("ok", 5), rec("nol", 0))));
        assertTrue(inputs.findAll().isEmpty());
        assertTrue(movements.findAll().isEmpty());
    }
}

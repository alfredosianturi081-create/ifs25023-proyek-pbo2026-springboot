package org.delcom.ifs25023springbootagristock.usecase;

import org.delcom.ifs25023springbootagristock.adapter.repository.AgriInputRepository;
import org.delcom.ifs25023springbootagristock.adapter.repository.AgriMovementRepository;
import org.delcom.ifs25023springbootagristock.domain.entity.AgriInput;
import org.delcom.ifs25023springbootagristock.domain.entity.AgriMovement;
import org.delcom.ifs25023springbootagristock.domain.entity.MovementType;
import org.delcom.ifs25023springbootagristock.domain.entity.MovementTypeFilter;
import org.delcom.ifs25023springbootagristock.domain.entity.Role;
import org.delcom.ifs25023springbootagristock.domain.entity.SortOption;
import org.delcom.ifs25023springbootagristock.domain.entity.User;
import org.delcom.ifs25023springbootagristock.domain.exception.EntityNotFoundException;
import org.delcom.ifs25023springbootagristock.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AgriStockUseCaseTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 10);

    private AgriInputRepository inputs;
    private AgriMovementRepository movements;
    private AgriStockUseCase stock;

    @BeforeEach
    void setUp() {
        inputs = new AgriInputRepository();
        movements = new AgriMovementRepository();
        stock = new AgriStockUseCase(inputs, movements,
                Clock.fixed(Instant.parse("2026-12-10T03:00:00Z"), ZoneId.of("UTC")));
    }

    private AgriInput padi() throws Exception {
        return stock.addInput(" Benih Padi ", " Benih ", " sak ", 3, 5, TODAY.plusDays(100), "inputs/a.png");
    }

    // ---------- Katalog ----------

    @Test
    void todayUsesInjectedClock() {
        assertEquals(TODAY, stock.today());
    }

    @Test
    void addInputTrimsAndStores() throws Exception {
        AgriInput padi = padi();
        assertEquals("Benih Padi", padi.getName());
        assertEquals("Benih", padi.getCategory());
        assertEquals("sak", padi.getUnit());
        assertEquals("inputs/a.png", padi.getImagePath());
        assertEquals(3, padi.getStock());
        assertNull(stock.addInput("Mulsa", "Perlengkapan", "roll", 0, 0, null, " ").getImagePath());
        assertNull(stock.addInput("X", "Y", "Z", 0, 0, null, null).getImagePath());
        assertEquals(3, inputs.findAll().size());
        assertEquals(TODAY, padi.getUpdatedAt().toLocalDate());
    }

    @Test
    void addInputValidatesEveryField() {
        assertThrows(ValidationException.class, () -> stock.addInput(" ", "K", "u", 1, 1, null, null));
        assertThrows(ValidationException.class, () -> stock.addInput(null, "K", "u", 1, 1, null, null));
        assertThrows(ValidationException.class, () -> stock.addInput("x".repeat(201), "K", "u", 1, 1, null, null));
        assertThrows(ValidationException.class, () -> stock.addInput("n", " ", "u", 1, 1, null, null));
        assertThrows(ValidationException.class, () -> stock.addInput("n", "k".repeat(101), "u", 1, 1, null, null));
        assertThrows(ValidationException.class, () -> stock.addInput("n", "K", null, 1, 1, null, null));
        assertThrows(ValidationException.class, () -> stock.addInput("n", "K", "u".repeat(51), 1, 1, null, null));
        assertThrows(ValidationException.class, () -> stock.addInput("n", "K", "u", null, 1, null, null));
        assertThrows(ValidationException.class, () -> stock.addInput("n", "K", "u", -1, 1, null, null));
        assertThrows(ValidationException.class,
                () -> stock.addInput("n", "K", "u", AgriStockUseCase.MAX_STOCK + 1, 1, null, null));
        assertThrows(ValidationException.class, () -> stock.addInput("n", "K", "u", 1, null, null, null));
        assertThrows(ValidationException.class, () -> stock.addInput("n", "K", "u", 1, -1, null, null));
        assertEquals("Stok tidak boleh negatif",
                assertThrows(ValidationException.class, () -> stock.addInput("n", "K", "u", -1, 1, null, null))
                        .getMessage());
        assertEquals("Stok minimum wajib diisi",
                assertThrows(ValidationException.class, () -> stock.addInput("n", "K", "u", 1, null, null, null))
                        .getMessage());
        assertTrue(inputs.findAll().isEmpty());
    }

    @Test
    void updateInputKeepsOrReplacesImage() throws Exception {
        AgriInput padi = padi();
        AgriInput kept = stock.updateInput(padi.getId(), new AgriStockUseCase.InputData("Padi Baru", "Benih Unggul", "kg", 9, 2, null, null));
        assertEquals("Padi Baru", kept.getName());
        assertEquals("Benih Unggul", kept.getCategory());
        assertEquals("kg", kept.getUnit());
        assertEquals(9, kept.getStock());
        assertEquals(2, kept.getMinStock());
        assertNull(kept.getExpiryDate());
        assertEquals("inputs/a.png", kept.getImagePath());

        assertEquals("inputs/b.png",
                stock.updateInput(padi.getId(), new AgriStockUseCase.InputData("P", "B", "kg", 1, 1, TODAY, "inputs/b.png")).getImagePath());
        assertNull(stock.updateInput(padi.getId(), new AgriStockUseCase.InputData("P", "B", "kg", 1, 1, TODAY, " ")).getImagePath());
    }

    @Test
    void updateInputErrors() throws Exception {
        AgriInput padi = padi();
        assertThrows(EntityNotFoundException.class, () -> stock.updateInput(99, new AgriStockUseCase.InputData("n", "k", "u", 1, 1, null, null)));
        assertThrows(ValidationException.class, () -> stock.updateInput(null, new AgriStockUseCase.InputData("n", "k", "u", 1, 1, null, null)));
        assertThrows(ValidationException.class, () -> stock.updateInput(padi.getId(), new AgriStockUseCase.InputData(" ", "k", "u", 1, 1, null, null)));
        assertThrows(ValidationException.class, () -> stock.updateInput(padi.getId(), new AgriStockUseCase.InputData("n", "k", "u", -1, 1, null, null)));
    }

    @Test
    void getInputValidatesId() throws Exception {
        AgriInput padi = padi();
        assertEquals(padi.getId(), stock.getInput(padi.getId()).getId());
        assertThrows(ValidationException.class, () -> stock.getInput(null));
        assertThrows(ValidationException.class, () -> stock.getInput(0));
        assertThrows(ValidationException.class, () -> stock.getInput(-4));
        assertThrows(EntityNotFoundException.class, () -> stock.getInput(999));
    }

    @Test
    void deleteInputRemovesItemWithoutHistoryOnly() throws Exception {
        AgriInput padi = padi();
        AgriInput urea = stock.addInput("Urea", "Pupuk", "kg", 10, 2, null, null);
        stock.recordMovement(1, padi.getId(), MovementType.IN, 1, null, null);

        assertThrows(ValidationException.class, () -> stock.deleteInput(padi.getId()));
        assertEquals(urea.getId(), stock.deleteInput(urea.getId()).getId());
        assertEquals(1, inputs.findAll().size());
        assertThrows(EntityNotFoundException.class, () -> stock.deleteInput(urea.getId()));
        assertThrows(ValidationException.class, () -> stock.deleteInput(null));
    }

    @Test
    void findInputByNameIgnoresCaseAndSpaces() throws Exception {
        padi();
        assertEquals("Benih Padi", stock.findInputByName("  benih PADI ").orElseThrow().getName());
        assertTrue(stock.findInputByName("tidak ada").isEmpty());
        assertTrue(stock.findInputByName(null).isEmpty());
    }

    @Test
    void listInputsSearchesNameAndCategoryAndSortsByName() throws Exception {
        stock.addInput("urea", "Pupuk", "kg", 1, 1, null, null);
        stock.addInput("Benih Jagung", "Benih", "pak", 1, 1, null, null);
        stock.addInput("Alat Semprot", "Perlengkapan", "unit", 1, 1, null, null);

        assertEquals(List.of("Alat Semprot", "Benih Jagung", "urea"),
                stock.listInputs(null).stream().map(AgriInput::getName).toList());
        assertEquals(3, stock.listInputs("  ").size());
        assertEquals(List.of("Benih Jagung"), stock.listInputs("JAGUNG").stream().map(AgriInput::getName).toList());
        assertEquals(List.of("urea"), stock.listInputs("pupuk").stream().map(AgriInput::getName).toList());
        assertTrue(stock.listInputs("zzz").isEmpty());
    }

    @Test
    void seedCreatesSampleDataOnceAndSummaryMatchesSpec() throws Exception {
        assertEquals(5, stock.seedSampleInputsIfEmpty());
        assertEquals(0, stock.seedSampleInputsIfEmpty());
        assertEquals(5, inputs.findAll().size());

        AgriStockUseCase.Summary summary = stock.getSummary();
        assertEquals(new AgriStockUseCase.Summary(5, 48, 2, 1), summary);
        assertEquals(5, summary.totalTypes());
        assertEquals(48, summary.totalUnits());
        assertEquals(2, summary.lowStock());
        assertEquals(1, summary.nearExpiry());
        assertEquals(TODAY.plusDays(15), stock.findInputByName("Pupuk NPK Mutiara 16-16-16").orElseThrow().getExpiryDate());
        assertNull(stock.findInputByName("Mulsa Plastik Hitam Perak").orElseThrow().getExpiryDate());
    }

    @Test
    void summaryOfEmptyCatalogIsZero() {
        assertEquals(new AgriStockUseCase.Summary(0, 0, 0, 0), stock.getSummary());
    }

    // ---------- Pergerakan ----------

    @Test
    void recordInIncreasesAndOutDecreasesStock() throws Exception {
        AgriInput padi = padi();
        AgriMovement in = stock.recordMovement(1, padi.getId(), MovementType.IN, 10, "  Restock  ", "proofs/a.png");
        assertEquals(13, stock.getInput(padi.getId()).getStock());
        assertEquals("Restock", in.getNote());
        assertEquals("proofs/a.png", in.getProofPath());
        assertEquals(MovementType.IN, in.getType());
        assertEquals(1, in.getUserId());
        assertNotNullId(in);

        AgriMovement out = stock.recordMovement(1, padi.getId(), MovementType.OUT, 13, null, " ");
        assertEquals(0, stock.getInput(padi.getId()).getStock());
        assertNull(out.getNote());
        assertNull(out.getProofPath());
        assertEquals(2, movements.findAll().size());
    }

    private static void assertNotNullId(AgriMovement movement) {
        assertTrue(movement.getId() != null && movement.getId() > 0);
    }

    @Test
    void outBeyondStockIsRejectedWithRemainingStock() throws Exception {
        AgriInput padi = padi();
        ValidationException ex = assertThrows(ValidationException.class,
                () -> stock.recordMovement(1, padi.getId(), MovementType.OUT, 5, null, null));
        assertEquals("Stok tidak cukup (tersisa 3)", ex.getMessage());
        assertEquals(3, stock.getInput(padi.getId()).getStock());
        assertTrue(movements.findAll().isEmpty());
    }

    @Test
    void recordMovementValidatesInput() throws Exception {
        AgriInput padi = padi();
        assertThrows(ValidationException.class, () -> stock.recordMovement(1, padi.getId(), null, 1, null, null));
        assertThrows(ValidationException.class, () -> stock.recordMovement(1, null, MovementType.IN, 1, null, null));
        assertThrows(EntityNotFoundException.class, () -> stock.recordMovement(1, 999, MovementType.IN, 1, null, null));
        assertThrows(ValidationException.class, () -> stock.recordMovement(1, padi.getId(), MovementType.IN, null, null, null));
        assertThrows(ValidationException.class, () -> stock.recordMovement(1, padi.getId(), MovementType.IN, 0, null, null));
        assertThrows(ValidationException.class, () -> stock.recordMovement(1, padi.getId(), MovementType.IN, -2, null, null));
        assertThrows(ValidationException.class,
                () -> stock.recordMovement(1, padi.getId(), MovementType.IN, 1, "x".repeat(501), null));
        assertThrows(ValidationException.class, () -> stock.recordMovement(1, padi.getId(), MovementType.IN,
                AgriStockUseCase.MAX_STOCK, null, null));
        assertEquals(3, stock.getInput(padi.getId()).getStock());
        assertTrue(movements.findAll().isEmpty());
    }

    @Test
    void failedMovementSaveRestoresStock() throws Exception {
        AgriMovementRepository failing = new AgriMovementRepository() {
            @Override
            public AgriMovement save(AgriMovement entity) {
                throw new IllegalStateException("db mati");
            }
        };
        AgriStockUseCase broken = new AgriStockUseCase(inputs, failing, Clock.systemUTC());
        AgriInput padi = padi();
        assertThrows(IllegalStateException.class,
                () -> broken.recordMovement(1, padi.getId(), MovementType.IN, 4, null, null));
        assertEquals(3, inputs.findById(padi.getId()).orElseThrow().getStock());
    }

    @Test
    void deleteMovementReversesItsEffect() throws Exception {
        AgriInput padi = padi();
        AgriMovement in = stock.recordMovement(1, padi.getId(), MovementType.IN, 7, null, null);
        AgriMovement out = stock.recordMovement(1, padi.getId(), MovementType.OUT, 4, null, null);
        assertEquals(6, stock.getInput(padi.getId()).getStock());

        assertEquals(out.getId(), stock.deleteMovement(1, out.getId()).getId());
        assertEquals(10, stock.getInput(padi.getId()).getStock());
        assertEquals(in.getId(), stock.deleteMovement(1, in.getId()).getId());
        assertEquals(3, stock.getInput(padi.getId()).getStock());
        assertTrue(movements.findAll().isEmpty());
    }

    @Test
    void deleteMovementErrors() throws Exception {
        AgriInput padi = padi();
        AgriMovement in = stock.recordMovement(1, padi.getId(), MovementType.IN, 7, null, null);
        stock.recordMovement(1, padi.getId(), MovementType.OUT, 9, null, null);

        assertThrows(ValidationException.class, () -> stock.deleteMovement(1, null));
        assertThrows(ValidationException.class, () -> stock.deleteMovement(1, 0));
        assertThrows(EntityNotFoundException.class, () -> stock.deleteMovement(1, 999));
        assertThrows(EntityNotFoundException.class, () -> stock.deleteMovement(2, in.getId()));
        // membatalkan IN saat stok sudah terpakai akan membuat stok negatif
        assertEquals("Stok tidak cukup (tersisa 1)",
                assertThrows(ValidationException.class, () -> stock.deleteMovement(1, in.getId())).getMessage());

        // membatalkan OUT yang membuat stok melewati batas maksimum
        stock.updateInput(padi.getId(), new AgriStockUseCase.InputData("P", "B", "sak", 10, 1, null, null));
        AgriMovement out = stock.recordMovement(1, padi.getId(), MovementType.OUT, 5, null, null);
        stock.updateInput(padi.getId(), new AgriStockUseCase.InputData("P", "B", "sak", AgriStockUseCase.MAX_STOCK, 1, null, null));
        assertThrows(ValidationException.class, () -> stock.deleteMovement(1, out.getId()));
        assertEquals(AgriStockUseCase.MAX_STOCK, stock.getInput(padi.getId()).getStock());
    }

    @Test
    void deleteMovementWithMissingItemFails() throws Exception {
        AgriInput padi = padi();
        AgriMovement in = stock.recordMovement(1, padi.getId(), MovementType.IN, 1, null, null);
        inputs.deleteById(padi.getId());
        assertThrows(EntityNotFoundException.class, () -> stock.deleteMovement(1, in.getId()));
    }

    @Test
    void listMovementsFiltersSearchesAndSorts() throws Exception {
        AgriInput padi = padi();
        AgriInput urea = stock.addInput("Urea", "Pupuk", "kg", 50, 5, null, null);
        stock.recordMovement(1, padi.getId(), MovementType.IN, 10, "restock awal", null);
        stock.recordMovement(1, urea.getId(), MovementType.OUT, 20, "dipakai sawah", null);
        stock.recordMovement(1, urea.getId(), MovementType.IN, 5, null, null);
        stock.recordMovement(2, urea.getId(), MovementType.IN, 1, "user lain", null);

        assertEquals(3, stock.listMovements(1, null, null, null).size());
        assertEquals(1, stock.listMovements(2, null, null, null).size());
        // default urutan = terbaru di atas
        AgriMovement newest = stock.listMovements(1, null, null, null).get(0).movement();
        assertEquals(5, newest.getQuantity());

        assertEquals(1, stock.listMovements(1, "  ", MovementTypeFilter.OUT, SortOption.NEWEST_FIRST).size());
        assertEquals(2, stock.listMovements(1, null, MovementTypeFilter.IN, null).size());
        assertEquals(3, stock.listMovements(1, null, MovementTypeFilter.ALL, null).size());
        assertEquals(2, stock.listMovements(1, "UREA", null, null).size());
        assertEquals(1, stock.listMovements(1, "sawah", null, null).size());
        assertEquals(1, stock.listMovements(1, "restock", MovementTypeFilter.IN, null).size());
        assertTrue(stock.listMovements(1, "sawah", MovementTypeFilter.IN, null).isEmpty());
        assertTrue(stock.listMovements(1, "tidak ada", null, null).isEmpty());

        AgriStockUseCase.MovementEntry first = stock.listMovements(1, null, null, SortOption.QUANTITY_DESC).get(0);
        assertEquals("Urea", first.inputName());
        assertEquals("kg", first.unit());
        assertEquals(20, first.movement().getQuantity());
        assertEquals(10, stock.listMovements(1, null, null, SortOption.OLDEST_FIRST).get(0).movement().getQuantity());
    }

    @Test
    void listMovementsToleratesMissingItem() throws Exception {
        AgriInput padi = padi();
        stock.recordMovement(1, padi.getId(), MovementType.IN, 1, null, null);
        inputs.deleteById(padi.getId());
        AgriStockUseCase.MovementEntry entry = stock.listMovements(1, null, null, null).get(0);
        assertEquals("-", entry.inputName());
        assertEquals("", entry.unit());
    }

    @Test
    void adminCanListOtherUsersButUserCannot() throws Exception {
        AgriInput padi = padi();
        stock.recordMovement(7, padi.getId(), MovementType.IN, 2, null, null);
        User admin = new User(1, "admin", "h", "Admin", Role.ADMIN, null);
        User budi = new User(7, "budi", "h", "Budi", Role.USER, null);

        assertEquals(1, stock.listMovementsForAdmin(admin, 7, null, null, null).size());
        assertThrows(ValidationException.class, () -> stock.listMovementsForAdmin(budi, 1, null, null, null));
        assertThrows(ValidationException.class, () -> stock.listMovementsForAdmin(null, 7, null, null, null));
        assertFalse(stock.listMovementsForAdmin(admin, 7, "padi", MovementTypeFilter.IN, SortOption.OLDEST_FIRST).isEmpty());
    }
}

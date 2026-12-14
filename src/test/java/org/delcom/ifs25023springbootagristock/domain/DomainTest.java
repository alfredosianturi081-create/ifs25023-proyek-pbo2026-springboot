package org.delcom.ifs25023springbootagristock.domain;

import org.delcom.ifs25023springbootagristock.TestData;
import org.delcom.ifs25023springbootagristock.domain.entity.AgriInput;
import org.delcom.ifs25023springbootagristock.domain.entity.AgriMovement;
import org.delcom.ifs25023springbootagristock.domain.entity.AiGeneratedAgriRecommendation;
import org.delcom.ifs25023springbootagristock.domain.entity.MovementType;
import org.delcom.ifs25023springbootagristock.domain.entity.MovementTypeFilter;
import org.delcom.ifs25023springbootagristock.domain.entity.Role;
import org.delcom.ifs25023springbootagristock.domain.entity.SortOption;
import org.delcom.ifs25023springbootagristock.domain.entity.User;
import org.delcom.ifs25023springbootagristock.domain.exception.EntityNotFoundException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DomainTest {

    private static AgriMovement mv(Integer id, int quantity, MovementType type, int minute) {
        return TestData.agriMovement(id, 1, 1, type, quantity, "n" + id, null, LocalDateTime.of(2026, 12, 1, 10, minute));
    }

    @Test
    void userAccessors() {
        User user = new User();
        user.setId(5);
        user.setUsername("budi");
        user.setPasswordHash("h");
        user.setFullName("Budi");
        user.setRole(Role.ADMIN);
        user.setPhotoPath("profiles/a.png");
        assertEquals(5, user.getId());
        assertEquals("budi", user.getUsername());
        assertEquals("h", user.getPasswordHash());
        assertEquals("Budi", user.getFullName());
        assertEquals("profiles/a.png", user.getPhotoPath());
        assertTrue(user.isAdmin());
        user.setRole(Role.USER);
        assertFalse(user.isAdmin());
        assertEquals("a", new User(1, "a", "h", "A", Role.USER, null).getUsername());
    }

    @Test
    void agriInputAccessorsAndRules() {
        AgriInput input = new AgriInput();
        LocalDate today = LocalDate.of(2026, 12, 10);
        input.setId(1);
        input.setName("Benih Padi");
        input.setCategory("Benih");
        input.setUnit("sak");
        input.setStock(3);
        input.setMinStock(5);
        input.setExpiryDate(today.plusDays(30));
        input.setImagePath("inputs/a.png");
        input.setUpdatedAt(LocalDateTime.of(2026, 12, 10, 8, 0));
        assertEquals(1, input.getId());
        assertEquals("Benih Padi", input.getName());
        assertEquals("Benih", input.getCategory());
        assertEquals("sak", input.getUnit());
        assertEquals(3, input.getStock());
        assertEquals(5, input.getMinStock());
        assertEquals(today.plusDays(30), input.getExpiryDate());
        assertEquals("inputs/a.png", input.getImagePath());
        assertEquals(LocalDateTime.of(2026, 12, 10, 8, 0), input.getUpdatedAt());

        assertTrue(input.isLowStock());
        input.setStock(5);
        assertTrue(input.isLowStock());
        input.setStock(6);
        assertFalse(input.isLowStock());

        assertTrue(input.isNearExpiry(today, 30));
        input.setExpiryDate(today.plusDays(31));
        assertFalse(input.isNearExpiry(today, 30));
        input.setExpiryDate(today.minusDays(3));
        assertTrue(input.isNearExpiry(today, 30));
        input.setExpiryDate(null);
        assertFalse(input.isNearExpiry(today, 30));
        assertNull(new AgriInput().getId());
    }

    @Test
    void agriMovementAccessors() {
        AgriMovement m = new AgriMovement();
        m.setId(2);
        m.setAgriInputId(3);
        m.setUserId(4);
        m.setType(MovementType.OUT);
        m.setQuantity(7);
        m.setNote("catatan");
        m.setProofPath("proofs/x.png");
        m.setCreatedAt(LocalDateTime.of(2026, 1, 1, 0, 0));
        assertEquals(2, m.getId());
        assertEquals(3, m.getAgriInputId());
        assertEquals(4, m.getUserId());
        assertEquals(MovementType.OUT, m.getType());
        assertEquals(7, m.getQuantity());
        assertEquals("catatan", m.getNote());
        assertEquals("proofs/x.png", m.getProofPath());
        assertEquals(LocalDateTime.of(2026, 1, 1, 0, 0), m.getCreatedAt());
        assertEquals(-7, m.signedQuantity());
        m.setType(MovementType.IN);
        assertEquals(7, m.signedQuantity());
    }

    @Test
    void movementTypeSignsAndLabels() {
        assertEquals(5, MovementType.IN.signedQuantity(5));
        assertEquals(-5, MovementType.OUT.signedQuantity(5));
        assertEquals("Stok Masuk", MovementType.IN.getLabel());
        assertEquals("Stok Keluar", MovementType.OUT.getLabel());
    }

    @Test
    void movementTypeFilterMatchesByType() {
        AgriMovement in = mv(1, 10, MovementType.IN, 1);
        AgriMovement out = mv(2, 10, MovementType.OUT, 2);
        assertTrue(MovementTypeFilter.ALL.matches(in));
        assertTrue(MovementTypeFilter.ALL.matches(out));
        assertTrue(MovementTypeFilter.IN.matches(in));
        assertFalse(MovementTypeFilter.IN.matches(out));
        assertTrue(MovementTypeFilter.OUT.matches(out));
        assertFalse(MovementTypeFilter.OUT.matches(in));
        for (MovementTypeFilter filter : MovementTypeFilter.values()) {
            assertFalse(filter.getLabel().isBlank());
        }
        assertEquals(3, MovementTypeFilter.values().length);
    }

    @Test
    void sortOptionsOrderMovements() {
        AgriMovement a = mv(1, 5, MovementType.IN, 1);
        AgriMovement b = mv(2, 1, MovementType.OUT, 2);
        AgriMovement c = mv(3, 9, MovementType.OUT, 3);
        AgriMovement d = mv(4, 3, MovementType.IN, 4);

        assertEquals(List.of(4, 3, 2, 1), ids(SortOption.NEWEST_FIRST, a, b, c, d));
        assertEquals(List.of(1, 2, 3, 4), ids(SortOption.OLDEST_FIRST, a, b, c, d));
        assertEquals(List.of(3, 1, 4, 2), ids(SortOption.QUANTITY_DESC, a, b, c, d));
        assertEquals(List.of(2, 4, 1, 3), ids(SortOption.QUANTITY_ASC, a, b, c, d));
        assertEquals(List.of(1, 4, 3, 2), ids(SortOption.IN_FIRST, a, b, c, d));
        assertEquals(List.of(3, 2, 1, 4), ids(SortOption.OUT_FIRST, a, b, c, d));
        for (SortOption option : SortOption.values()) {
            assertFalse(option.getLabel().isBlank());
        }
        AgriMovement noDate = TestData.agriMovement(9, 1, 1, MovementType.IN, 1, null, null, null);
        assertEquals(9, ids(SortOption.NEWEST_FIRST, noDate, a).get(1));
        assertEquals(9, ids(SortOption.OLDEST_FIRST, noDate, a).get(1));
    }

    private static List<Integer> ids(SortOption option, AgriMovement... items) {
        List<AgriMovement> list = new ArrayList<>(List.of(items));
        list.sort(option.getComparator());
        return list.stream().map(AgriMovement::getId).toList();
    }

    @Test
    void recommendationIsAValueRecord() {
        AiGeneratedAgriRecommendation r = new AiGeneratedAgriRecommendation("Benih", "Benih", "sak", 10, "alasan");
        assertEquals("Benih", r.name());
        assertEquals("Benih", r.category());
        assertEquals("sak", r.unit());
        assertEquals(10, r.suggestedQuantity());
        assertEquals("alasan", r.reason());
        assertEquals(r, new AiGeneratedAgriRecommendation("Benih", "Benih", "sak", 10, "alasan"));
    }

    @Test
    void entityNotFoundExceptionMessageContainsEntityAndId() {
        assertEquals("Item dengan ID 7 tidak ditemukan", new EntityNotFoundException("Item", 7).getMessage());
    }
}
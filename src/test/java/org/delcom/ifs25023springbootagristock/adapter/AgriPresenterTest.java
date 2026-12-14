package org.delcom.ifs25023springbootagristock.adapter;

import org.delcom.ifs25023springbootagristock.TestData;
import org.delcom.ifs25023springbootagristock.adapter.presenter.AgriPresenter;
import org.delcom.ifs25023springbootagristock.domain.entity.AgriInput;
import org.delcom.ifs25023springbootagristock.domain.entity.AgriMovement;
import org.delcom.ifs25023springbootagristock.domain.entity.AiGeneratedAgriRecommendation;
import org.delcom.ifs25023springbootagristock.domain.entity.MovementType;
import org.delcom.ifs25023springbootagristock.domain.entity.Role;
import org.delcom.ifs25023springbootagristock.domain.entity.User;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AgriPresenterTest {

    private final AgriPresenter presenter = new AgriPresenter();
    private final AgriInput padi = TestData.agriInput(1, "Benih Padi", "Benih", "sak", 1250, 5, null, null,
            LocalDateTime.of(2026, 12, 10, 8, 5));
    private final AgriMovement movement = TestData.agriMovement(4, 1, 1, MovementType.IN, 10, null, null,
            LocalDateTime.of(2026, 12, 10, 8, 5));

    @Test
    void formatsQuantityDatesAndUser() {
        assertEquals("1,250 sak", presenter.formatQuantity(1250, "sak"));
        assertEquals("0 kg", presenter.formatQuantity(0, "kg"));
        assertEquals("10-12-2026 08:05", presenter.formatDateTime(padi.getUpdatedAt()));
        assertEquals("-", presenter.formatDateTime(null));
        assertEquals("12-03-2027", presenter.formatDate(LocalDate.of(2027, 3, 12)));
        assertEquals("-", presenter.formatDate(null));
        assertEquals("Budi (budi)", presenter.formatUserName(new User(1, "budi", "h", "Budi", Role.USER, null)));
    }

    @Test
    void formatsLines() {
        assertEquals("[1] Benih Padi | 1,250 sak", presenter.formatInputLine(padi));
        assertEquals("[4] Stok Masuk | 10 sak | Benih Padi", presenter.formatMovementLine(movement, "Benih Padi", "sak"));
        assertEquals("Urea | Pupuk | 20 karung", presenter.formatAiLine(
                new AiGeneratedAgriRecommendation("Urea", "Pupuk", "karung", 20, "alasan")));
    }

    @Test
    void buildsMessages() {
        assertEquals("Item berhasil ditambahkan: [1] Benih Padi | 1,250 sak", presenter.showInputAdded(padi));
        assertEquals("Item berhasil diubah: [1] Benih Padi | 1,250 sak", presenter.showInputUpdated(padi));
        assertEquals("Item berhasil dihapus: [1] Benih Padi | 1,250 sak", presenter.showInputDeleted(padi));
        assertEquals("Stok Masuk berhasil dicatat: 10 sak Benih Padi (stok sekarang 1,250 sak)",
                presenter.showMovementRecorded(movement, padi));
        assertEquals("Pergerakan berhasil dihapus: [4] Stok Masuk | 10 sak | Benih Padi",
                presenter.showMovementDeleted(movement, "Benih Padi", "sak"));
        assertEquals("1 item di-restock dan 2 item baru ditambahkan dari rekomendasi AI",
                presenter.showAiApplySuccess(1, 2));
        assertEquals("Pesan", presenter.showValidationError("Pesan"));
        assertEquals("Terjadi kesalahan", presenter.showValidationError(null));
        assertEquals("Terjadi kesalahan", presenter.showValidationError(" "));
    }
}

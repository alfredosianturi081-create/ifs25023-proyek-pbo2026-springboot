package org.delcom.ifs25023springbootagristock.adapter.presenter;

import org.delcom.ifs25023springbootagristock.domain.entity.AgriInput;
import org.delcom.ifs25023springbootagristock.domain.entity.AgriMovement;
import org.delcom.ifs25023springbootagristock.domain.entity.AiGeneratedAgriRecommendation;
import org.delcom.ifs25023springbootagristock.domain.entity.User;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Format tampilan jumlah, tanggal, baris item/pergerakan, dan pesan notifikasi. */
public class AgriPresenter {
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    /** Contoh: (1250, "sak") -> "1,250 sak". */
    public String formatQuantity(int quantity, String unit) {
        return String.format(Locale.US, "%,d %s", quantity, unit);
    }

    public String formatDateTime(LocalDateTime value) {
        return value == null ? "-" : DATE_TIME.format(value);
    }

    public String formatDate(LocalDate value) {
        return value == null ? "-" : DATE.format(value);
    }

    public String formatUserName(User user) {
        return user.getFullName() + " (" + user.getUsername() + ")";
    }

    /** Contoh: "[1] Benih Padi | 3 sak". */
    public String formatInputLine(AgriInput input) {
        return "[" + input.getId() + "] " + input.getName() + " | " + formatQuantity(input.getStock(), input.getUnit());
    }

    /** Contoh: "[4] Stok Masuk | 10 sak | Benih Padi". */
    public String formatMovementLine(AgriMovement movement, String inputName, String unit) {
        return "[" + movement.getId() + "] " + movement.getType().getLabel() + " | "
                + formatQuantity(movement.getQuantity(), unit) + " | " + inputName;
    }

    /** Contoh: "Benih Padi | Benih | 10 sak" (baris preview hasil AI). */
    public String formatAiLine(AiGeneratedAgriRecommendation item) {
        return item.name() + " | " + item.category() + " | " + formatQuantity(item.suggestedQuantity(), item.unit());
    }

    public String showInputAdded(AgriInput input) {
        return "Item berhasil ditambahkan: " + formatInputLine(input);
    }

    public String showInputUpdated(AgriInput input) {
        return "Item berhasil diubah: " + formatInputLine(input);
    }

    public String showInputDeleted(AgriInput input) {
        return "Item berhasil dihapus: " + formatInputLine(input);
    }

    public String showMovementRecorded(AgriMovement movement, AgriInput input) {
        return movement.getType().getLabel() + " berhasil dicatat: "
                + formatQuantity(movement.getQuantity(), input.getUnit()) + " " + input.getName()
                + " (stok sekarang " + formatQuantity(input.getStock(), input.getUnit()) + ")";
    }

    public String showMovementDeleted(AgriMovement movement, String inputName, String unit) {
        return "Pergerakan berhasil dihapus: " + formatMovementLine(movement, inputName, unit);
    }

    public String showAiApplySuccess(int restocked, int created) {
        return restocked + " item di-restock dan " + created + " item baru ditambahkan dari rekomendasi AI";
    }

    public String showValidationError(String message) {
        return message == null || message.isBlank() ? "Terjadi kesalahan" : message;
    }
}

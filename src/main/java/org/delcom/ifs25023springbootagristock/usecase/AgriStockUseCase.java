package org.delcom.ifs25023springbootagristock.usecase;

import org.delcom.ifs25023springbootagristock.domain.entity.AgriInput;
import org.delcom.ifs25023springbootagristock.domain.entity.AgriMovement;
import org.delcom.ifs25023springbootagristock.domain.entity.MovementType;
import org.delcom.ifs25023springbootagristock.domain.entity.MovementTypeFilter;
import org.delcom.ifs25023springbootagristock.domain.entity.SortOption;
import org.delcom.ifs25023springbootagristock.domain.entity.User;
import org.delcom.ifs25023springbootagristock.domain.exception.DomainException;
import org.delcom.ifs25023springbootagristock.domain.exception.EntityNotFoundException;
import org.delcom.ifs25023springbootagristock.domain.exception.ValidationException;
import org.delcom.ifs25023springbootagristock.domain.repository.IAgriInputRepository;
import org.delcom.ifs25023springbootagristock.domain.repository.IAgriMovementRepository;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Proses bisnis stok benih & pupuk: katalog, pergerakan IN/OUT, riwayat, dan ringkasan dashboard. */
public class AgriStockUseCase {
    public static final int MAX_STOCK = 1_000_000;
    public static final int NEAR_EXPIRY_DAYS = 30;
    static final int MAX_NAME_LENGTH = 200;
    static final int MAX_CATEGORY_LENGTH = 100;
    static final int MAX_UNIT_LENGTH = 50;
    static final int MAX_NOTE_LENGTH = 500;

    /** Ringkasan empat kartu dashboard. */
    public record Summary(int totalTypes, long totalUnits, int lowStock, int nearExpiry) {
    }

    /** Satu baris riwayat pergerakan lengkap dengan nama dan satuan item. */
    public record MovementEntry(AgriMovement movement, String inputName, String unit) {
    }

    /** Data isian katalog yang dikirim dari form saat mengubah item. imagePath null = gambar lama dipertahankan. */
    public record InputData(String name, String category, String unit, Integer stock, Integer minStock,
                            LocalDate expiryDate, String imagePath) {
    }

    private final IAgriInputRepository inputRepository;
    private final IAgriMovementRepository movementRepository;
    private final Clock clock;

    public AgriStockUseCase(IAgriInputRepository inputRepository, IAgriMovementRepository movementRepository,
                            Clock clock) {
        this.inputRepository = inputRepository;
        this.movementRepository = movementRepository;
        this.clock = clock;
    }

    public LocalDate today() {
        return LocalDate.now(clock);
    }

    // ---------- Katalog ----------

    public AgriInput addInput(String name, String category, String unit, Integer stock, Integer minStock,
                              LocalDate expiryDate, String imagePath) throws ValidationException {
        AgriInput input = new AgriInput();
        input.setName(requireText(name, "Nama", MAX_NAME_LENGTH));
        input.setCategory(requireText(category, "Kategori", MAX_CATEGORY_LENGTH));
        input.setUnit(requireText(unit, "Satuan", MAX_UNIT_LENGTH));
        input.setStock(requireStock(stock, "Stok"));
        input.setMinStock(requireStock(minStock, "Stok minimum"));
        input.setExpiryDate(expiryDate);
        input.setImagePath(blankToNull(imagePath));
        input.setUpdatedAt(LocalDateTime.now(clock));
        return inputRepository.save(input);
    }

    /** Mengubah item katalog. imagePath null berarti gambar lama dipertahankan. */
    public AgriInput updateInput(Integer id, InputData data) throws DomainException {
        AgriInput existing = getInput(id);
        existing.setName(requireText(data.name(), "Nama", MAX_NAME_LENGTH));
        existing.setCategory(requireText(data.category(), "Kategori", MAX_CATEGORY_LENGTH));
        existing.setUnit(requireText(data.unit(), "Satuan", MAX_UNIT_LENGTH));
        existing.setStock(requireStock(data.stock(), "Stok"));
        existing.setMinStock(requireStock(data.minStock(), "Stok minimum"));
        existing.setExpiryDate(data.expiryDate());
        if (data.imagePath() != null) {
            existing.setImagePath(blankToNull(data.imagePath()));
        }
        existing.setUpdatedAt(LocalDateTime.now(clock));
        return inputRepository.save(existing);
    }

    /** Menghapus item; ditolak bila item masih punya riwayat pergerakan. */
    public AgriInput deleteInput(Integer id) throws DomainException {
        AgriInput existing = getInput(id);
        if (!movementRepository.findBy(m -> m.getAgriInputId() == existing.getId()).isEmpty()) {
            throw new ValidationException("Item masih memiliki riwayat pergerakan stok dan tidak dapat dihapus");
        }
        inputRepository.deleteById(existing.getId());
        return existing;
    }

    public AgriInput getInput(Integer id) throws DomainException {
        if (id == null || id <= 0) {
            throw new ValidationException("ID item tidak valid");
        }
        return inputRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Item", id));
    }

    public Optional<AgriInput> findInputByName(String name) {
        String clean = Objects.toString(name, "").trim();
        return inputRepository.findBy(i -> i.getName().equalsIgnoreCase(clean)).stream().findFirst();
    }

    /** Daftar katalog: cari nama / kategori (case-insensitive), diurutkan menurut nama. */
    public List<AgriInput> listInputs(String keyword) {
        String needle = normalize(keyword);
        return inputRepository.findAll().stream()
                .filter(i -> (i.getName() + " " + i.getCategory()).toLowerCase(Locale.ROOT).contains(needle))
                .sorted(Comparator.comparing(AgriInput::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    public Summary getSummary() {
        List<AgriInput> all = inputRepository.findAll();
        LocalDate today = today();
        long units = all.stream().mapToLong(AgriInput::getStock).sum();
        int low = (int) all.stream().filter(AgriInput::isLowStock).count();
        int near = (int) all.stream().filter(i -> i.isNearExpiry(today, NEAR_EXPIRY_DAYS)).count();
        return new Summary(all.size(), units, low, near);
    }

    // ---------- Pergerakan stok ----------

    /** Mencatat pergerakan IN/OUT dan memperbarui stok item secara konsisten. */
    public synchronized AgriMovement recordMovement(int userId, Integer inputId, MovementType type,
                                                    Integer quantity, String note, String proofPath)
            throws DomainException {
        if (type == null) {
            throw new ValidationException("Tipe pergerakan wajib dipilih");
        }
        AgriInput input = getInput(inputId);
        if (quantity == null || quantity <= 0) {
            throw new ValidationException("Jumlah harus lebih dari 0");
        }
        String cleanNote = optionalText(note, "Catatan", MAX_NOTE_LENGTH);
        int oldStock = input.getStock();
        int newStock = checkStock(oldStock + type.signedQuantity(quantity), oldStock);
        AgriMovement movement = new AgriMovement();
        movement.setAgriInputId(input.getId());
        movement.setUserId(userId);
        movement.setType(type);
        movement.setQuantity(quantity);
        movement.setNote(cleanNote);
        movement.setProofPath(blankToNull(proofPath));
        movement.setCreatedAt(LocalDateTime.now(clock));
        return persistMovement(input, newStock, oldStock, movement);
    }

    /** Menghapus pergerakan milik pengguna dan membalik efeknya pada stok. */
    public synchronized AgriMovement deleteMovement(int userId, Integer movementId) throws DomainException {
        if (movementId == null || movementId <= 0) {
            throw new ValidationException("ID pergerakan tidak valid");
        }
        AgriMovement movement = movementRepository.findById(movementId)
                .filter(m -> m.getUserId() == userId)
                .orElseThrow(() -> new EntityNotFoundException("Pergerakan", movementId));
        AgriInput input = getInput(movement.getAgriInputId());
        input.setStock(checkStock(input.getStock() - movement.signedQuantity(), input.getStock()));
        input.setUpdatedAt(LocalDateTime.now(clock));
        inputRepository.save(input);
        movementRepository.deleteById(movement.getId());
        return movement;
    }

    /** Riwayat pergerakan milik pengguna: cari (nama item / catatan) + filter tipe + urutan (default terbaru). */
    public List<MovementEntry> listMovements(int userId, String keyword, MovementTypeFilter typeFilter,
                                             SortOption sortOption) {
        String needle = normalize(keyword);
        MovementTypeFilter filter = Objects.requireNonNullElse(typeFilter, MovementTypeFilter.ALL);
        SortOption sort = Objects.requireNonNullElse(sortOption, SortOption.NEWEST_FIRST);
        Map<Integer, AgriInput> inputs = inputRepository.findAll().stream()
                .collect(Collectors.toMap(AgriInput::getId, Function.identity()));
        return movementRepository.findByUserId(userId).stream()
                .filter(filter::matches)
                .map(m -> toEntry(m, inputs))
                .filter(e -> (e.inputName() + " " + Objects.toString(e.movement().getNote(), ""))
                        .toLowerCase(Locale.ROOT).contains(needle))
                .sorted(Comparator.comparing(MovementEntry::movement, sort.getComparator()))
                .toList();
    }

    /** Admin melihat riwayat pergerakan pengguna lain (read-only). */
    public List<MovementEntry> listMovementsForAdmin(User admin, int targetUserId, String keyword,
                                                     MovementTypeFilter typeFilter, SortOption sortOption)
            throws ValidationException {
        if (admin == null || !admin.isAdmin()) {
            throw new ValidationException("Hanya admin yang dapat melihat pergerakan pengguna lain");
        }
        return listMovements(targetUserId, keyword, typeFilter, sortOption);
    }

    // ---------- Seed ----------

    /** Mengisi katalog dengan contoh data bila masih kosong; mengembalikan jumlah item yang dibuat. */
    public int seedSampleInputsIfEmpty() throws ValidationException {
        if (!inputRepository.findAll().isEmpty()) {
            return 0;
        }
        LocalDate today = today();
        addInput("Benih Padi Inpari 32", "Benih", "sak", 3, 5, LocalDate.of(2027, 3, 12), null);
        addInput("Pupuk NPK Mutiara 16-16-16", "Pupuk", "karung", 20, 10, today.plusDays(15), null);
        addInput("Benih Jagung Hibrida Bisi-18", "Benih", "pack", 2, 3, LocalDate.of(2027, 1, 20), null);
        addInput("Mulsa Plastik Hitam Perak", "Perlengkapan", "roll", 15, 5, null, null);
        addInput("Pupuk Organik Cair Hayati", "Pupuk", "botol", 8, 4, LocalDate.of(2028, 5, 10), null);
        return 5;
    }

    // ---------- Util ----------

    private AgriMovement persistMovement(AgriInput input, int newStock, int oldStock, AgriMovement movement) {
        input.setStock(newStock);
        input.setUpdatedAt(movement.getCreatedAt());
        inputRepository.save(input);
        try {
            return movementRepository.save(movement);
        } catch (RuntimeException ex) {
            // Gagal mencatat riwayat: kembalikan stok agar data tetap konsisten.
            input.setStock(oldStock);
            inputRepository.save(input);
            throw ex;
        }
    }

    private static MovementEntry toEntry(AgriMovement movement, Map<Integer, AgriInput> inputs) {
        Optional<AgriInput> input = Optional.ofNullable(inputs.get(movement.getAgriInputId()));
        return new MovementEntry(movement, input.map(AgriInput::getName).orElse("-"),
                input.map(AgriInput::getUnit).orElse(""));
    }

    private static int checkStock(int newStock, int currentStock) throws ValidationException {
        if (newStock < 0) {
            throw new ValidationException("Stok tidak cukup (tersisa " + currentStock + ")");
        }
        if (newStock > MAX_STOCK) {
            throw new ValidationException("Stok melebihi batas maksimum (" + MAX_STOCK + ")");
        }
        return newStock;
    }

    private static String normalize(String keyword) {
        return Objects.toString(keyword, "").trim().toLowerCase(Locale.ROOT);
    }

    private static String requireText(String value, String label, int max) throws ValidationException {
        String clean = Objects.toString(value, "").trim();
        if (clean.isEmpty()) {
            throw new ValidationException(label + " tidak boleh kosong");
        }
        return limit(clean, label, max);
    }

    private static String optionalText(String value, String label, int max) throws ValidationException {
        String clean = Objects.toString(value, "").trim();
        return limit(clean, label, max).isEmpty() ? null : clean;
    }

    private static String limit(String clean, String label, int max) throws ValidationException {
        if (clean.length() > max) {
            throw new ValidationException(label + " maksimal " + max + " karakter");
        }
        return clean;
    }

    private static int requireStock(Integer value, String label) throws ValidationException {
        if (value == null) {
            throw new ValidationException(label + " wajib diisi");
        }
        if (value < 0) {
            throw new ValidationException(label + " tidak boleh negatif");
        }
        if (value > MAX_STOCK) {
            throw new ValidationException(label + " maksimal " + MAX_STOCK);
        }
        return value;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}

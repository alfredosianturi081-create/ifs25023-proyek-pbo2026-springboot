package org.delcom.ifs25023springbootagristock.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.streams.UploadHandler;
import org.delcom.ifs25023springbootagristock.adapter.presenter.AgriPresenter;
import org.delcom.ifs25023springbootagristock.adapter.storage.FileStorage;
import org.delcom.ifs25023springbootagristock.domain.entity.AgriInput;
import org.delcom.ifs25023springbootagristock.domain.entity.AgriMovement;
import org.delcom.ifs25023springbootagristock.domain.entity.AiGeneratedAgriRecommendation;
import org.delcom.ifs25023springbootagristock.domain.entity.MovementType;
import org.delcom.ifs25023springbootagristock.domain.entity.MovementTypeFilter;
import org.delcom.ifs25023springbootagristock.domain.entity.SortOption;
import org.delcom.ifs25023springbootagristock.domain.entity.User;
import org.delcom.ifs25023springbootagristock.domain.exception.DomainException;
import org.delcom.ifs25023springbootagristock.domain.repository.IUserRepository;
import org.delcom.ifs25023springbootagristock.framework.auth.AuthSession;
import org.delcom.ifs25023springbootagristock.usecase.AgriAiUseCase;
import org.delcom.ifs25023springbootagristock.usecase.AgriStockUseCase;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;

/** Dashboard stok benih & pupuk: ringkasan, katalog, riwayat pergerakan IN/OUT, dan rekomendasi AI. */
@Route(value = "", layout = MainLayout.class)
@PageTitle("AgriStock")
public class AgriStockView extends VerticalLayout {
    private static final String BACKGROUND = "background";
    private static final String COLOR = "color";
    private static final String COLOR_4B5563 = "#4B5563";
    private static final String COLOR_991B1B = "#991B1B";
    private static final String FLEX_WRAP = "flex-wrap";
    private static final String DISPLAY = "display";
    private static final String BLOCK = "block";
    private static final String FONT_SIZE = "font-size";
    private static final String FONT_WEIGHT = "font-weight";
    private static final String MARGIN_TOP = "margin-top";
    private static final String CURSOR = "cursor";
    private static final String POINTER = "pointer";
    private static final String KATEGORI = "Kategori";
    private static final String COLOR_FEE2E2 = "#FEE2E2";
    private static final String HAPUS = "Hapus";
    private static final String JUMLAH = "Jumlah";
    private static final String BATAL = "Batal";


    private static final long MAX_UPLOAD_BYTES = 5L * 1024 * 1024;

    private final AgriStockUseCase stockUseCase;
    private final AgriAiUseCase aiUseCase;
    private final AgriPresenter presenter;
    private final FileStorage fileStorage;
    private final IUserRepository userRepository;

    private final Grid<AgriInput> inputGrid = new Grid<>(AgriInput.class, false);
    private final Grid<AgriStockUseCase.MovementEntry> movementGrid = new Grid<>();
    private final TextField searchField = new TextField();
    private final TextField movementSearchField = new TextField();
    private final Select<MovementTypeFilter> typeFilterSelect = new Select<>();
    private final Select<SortOption> sortSelect = new Select<>();
    private final Span inputStatus = new Span();
    private final Span movementStatus = new Span();
    private final Span totalTypes = new Span("0");
    private final Span totalUnits = new Span("0");
    private final Span lowStock = new Span("0");
    private final Span nearExpiry = new Span("0");
    private final VerticalLayout catalogPanel = new VerticalLayout();
    private final VerticalLayout historyPanel = new VerticalLayout();

    public AgriStockView(AgriStockUseCase stockUseCase, AgriAiUseCase aiUseCase, AgriPresenter presenter,
                         FileStorage fileStorage, IUserRepository userRepository) {
        this.stockUseCase = stockUseCase;
        this.aiUseCase = aiUseCase;
        this.presenter = presenter;
        this.fileStorage = fileStorage;
        this.userRepository = userRepository;

        setSizeFull();
        setPadding(true);
        setSpacing(false);
        getStyle().set(BACKGROUND, "#F3F4F6");

        H1 title = new H1("Stok Benih Unggul & Pupuk");
        title.getStyle().set("margin", "0");
        Paragraph subtitle = new Paragraph(
                "Kelola katalog, catat stok masuk / keluar, dan minta rekomendasi pengadaan dari AI.");
        subtitle.getStyle().set("margin", "0").set(COLOR, COLOR_4B5563);

        configureInputGrid();
        configureMovementGrid();
        buildCatalogPanel();
        buildHistoryPanel();

        Tab catalogTab = new Tab("Katalog Benih & Pupuk");
        Tab historyTab = new Tab("Riwayat Pergerakan Stok");
        Tabs tabs = new Tabs(catalogTab, historyTab);
        tabs.addSelectedChangeListener(event -> {
            boolean catalog = event.getSelectedTab() == catalogTab;
            catalogPanel.setVisible(catalog);
            historyPanel.setVisible(!catalog);
        });
        historyPanel.setVisible(false);

        Div card = PageCard.wrap(title, subtitle, buildSummary(), tabs, catalogPanel, historyPanel);
        add(card);
        expand(card);
        refreshAll();
    }

    private User requireUser() {
        return AuthSession.currentUser(userRepository)
                .orElseThrow(() -> new IllegalStateException("Sesi login tidak ditemukan"));
    }

    // ---------- Ringkasan ----------

    private Component buildSummary() {
        HorizontalLayout row = new HorizontalLayout(
                summaryCard("Total Jenis Benih & Pupuk", totalTypes, "#EFF6FF", "#2563EB", "#1E3A8A"),
                summaryCard("Total Unit Tersedia", totalUnits, "#ECFDF5", "#059669", "#065F46"),
                summaryCard("Stok Menipis", lowStock, "#FEF2F2", "#DC2626", COLOR_991B1B),
                summaryCard("Mendekati Kedaluwarsa", nearExpiry, "#FFFBEB", "#D97706", "#92400E"));
        row.setWidthFull();
        row.setPadding(false);
        row.setSpacing(true);
        row.getStyle().set(FLEX_WRAP, "wrap");
        return row;
    }

    private Div summaryCard(String label, Span value, String background, String accent, String valueColor) {
        Span caption = new Span(label);
        caption.getStyle()
                .set(DISPLAY, BLOCK)
                .set(FONT_SIZE, "0.875rem")
                .set(FONT_WEIGHT, "500")
                .set(COLOR, accent);
        value.getStyle()
                .set(DISPLAY, BLOCK)
                .set(MARGIN_TOP, "0.35rem")
                .set(FONT_SIZE, "1.35rem")
                .set(FONT_WEIGHT, "700")
                .set("line-height", "1.2")
                .set(COLOR, valueColor);
        Div card = new Div(caption, value);
        card.getStyle()
                .set("flex", "1 1 200px")
                .set("min-width", "0")
                .set(BACKGROUND, background)
                .set("border", "1px solid " + accent)
                .set("border-left", "6px solid " + accent)
                .set("border-radius", "12px")
                .set("padding", "1rem 1.1rem")
                .set("box-sizing", "border-box");
        return card;
    }

    // ---------- Panel katalog ----------

    private void buildCatalogPanel() {
        searchField.setPlaceholder("Cari nama / kategori...");
        searchField.setPrefixComponent(VaadinIcon.SEARCH.create());
        searchField.setClearButtonVisible(true);
        searchField.setValueChangeMode(ValueChangeMode.LAZY);
        searchField.setValueChangeTimeout(300);
        searchField.setWidth("260px");
        searchField.addValueChangeListener(event -> refreshAll());

        Button reloadButton = new Button("Muat Ulang", VaadinIcon.REFRESH.create(), event -> refreshAll());
        reloadButton.getStyle().set(CURSOR, POINTER);

        Button aiButton = new Button("Generate AI", VaadinIcon.MAGIC.create(), event -> openAiDialog());
        aiButton.addThemeVariants(ButtonVariant.LUMO_CONTRAST);
        aiButton.getStyle().set(CURSOR, POINTER);
        aiButton.setId("generate-ai");

        Button movementButton = new Button("Catat Pergerakan IN/OUT", VaadinIcon.EXCHANGE.create(),
                event -> openMovementDialog(null, MovementType.IN));
        movementButton.addThemeVariants(ButtonVariant.LUMO_SUCCESS);
        movementButton.getStyle().set(CURSOR, POINTER);
        movementButton.setId("record-movement");

        Button addButton = new Button("Tambah Item", VaadinIcon.PLUS.create(), event -> openInputDialog(null));
        addButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        addButton.getStyle().set(CURSOR, POINTER);
        addButton.setId("add-input");

        HorizontalLayout toolbar = new HorizontalLayout(searchField, reloadButton, aiButton, movementButton, addButton);
        toolbar.setWidthFull();
        toolbar.setPadding(false);
        toolbar.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.BASELINE);
        toolbar.getStyle().set(FLEX_WRAP, "wrap");

        catalogPanel.setPadding(false);
        catalogPanel.setSpacing(true);
        catalogPanel.setSizeFull();
        catalogPanel.add(toolbar, inputStatus, inputGrid);
        catalogPanel.expand(inputGrid);
    }

    private void configureInputGrid() {
        inputGrid.addComponentColumn(this::createImagePreview).setHeader("Gambar").setKey("image")
                .setAutoWidth(true).setFlexGrow(0).setSortable(false);
        inputGrid.addColumn(AgriInput::getName).setHeader("Nama").setKey("name").setFlexGrow(1)
                .setComparator(Comparator.comparing(AgriInput::getName, String.CASE_INSENSITIVE_ORDER));
        inputGrid.addColumn(AgriInput::getCategory).setHeader(KATEGORI).setKey("category").setAutoWidth(true);
        inputGrid.addComponentColumn(this::createStockCell).setHeader("Stok").setKey("stock").setAutoWidth(true)
                .setComparator(Comparator.comparingInt(AgriInput::getStock));
        inputGrid.addColumn(i -> presenter.formatQuantity(i.getMinStock(), i.getUnit()))
                .setHeader("Stok Min").setKey("minStock").setAutoWidth(true)
                .setComparator(Comparator.comparingInt(AgriInput::getMinStock));
        inputGrid.addComponentColumn(this::createExpiryCell).setHeader("Kedaluwarsa").setKey("expiry")
                .setAutoWidth(true).setSortable(false);
        inputGrid.addComponentColumn(this::createInputActions).setHeader("Tindakan").setKey("actions")
                .setAutoWidth(true).setFlexGrow(0).setSortable(false);
        inputGrid.addItemDoubleClickListener(event -> openInputDialog(event.getItem()));
        inputGrid.setSizeFull();
        inputGrid.setMinHeight("320px");
        GridStyles.apply(inputGrid);
    }

    private Component createImagePreview(AgriInput input) {
        if (input.getImagePath() == null || input.getImagePath().isBlank()) {
            return new Span("-");
        }
        return ImagePreviewDialog.clickableThumbnail("/uploads/" + input.getImagePath(), input.getName(), "40px");
    }

    private Component createStockCell(AgriInput input) {
        Span quantity = new Span(presenter.formatQuantity(input.getStock(), input.getUnit()));
        HorizontalLayout cell = new HorizontalLayout(quantity);
        cell.setPadding(false);
        cell.setSpacing(true);
        cell.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.CENTER);
        if (input.isLowStock()) {
            cell.add(badge("Stok Menipis", COLOR_FEE2E2, COLOR_991B1B));
        }
        return cell;
    }

    private Component createExpiryCell(AgriInput input) {
        LocalDate today = stockUseCase.today();
        Span date = new Span(presenter.formatDate(input.getExpiryDate()));
        HorizontalLayout cell = new HorizontalLayout(date);
        cell.setPadding(false);
        cell.setSpacing(true);
        cell.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.CENTER);
        if (input.isNearExpiry(today, AgriStockUseCase.NEAR_EXPIRY_DAYS)) {
            boolean expired = input.getExpiryDate().isBefore(today);
            cell.add(expired
                    ? badge("Kedaluwarsa", COLOR_FEE2E2, COLOR_991B1B)
                    : badge("Segera Kedaluwarsa", "#FEF3C7", "#92400E"));
        }
        return cell;
    }

    private Span badge(String text, String background, String color) {
        Span badge = new Span(text);
        badge.getStyle()
                .set(DISPLAY, "inline-block")
                .set("padding", "0.15rem 0.6rem")
                .set("border-radius", "999px")
                .set(FONT_SIZE, "0.8rem")
                .set(FONT_WEIGHT, "600")
                .set("white-space", "nowrap")
                .set(BACKGROUND, background)
                .set(COLOR, color);
        return badge;
    }

    private Component createInputActions(AgriInput input) {
        Button move = new Button("Catat", VaadinIcon.EXCHANGE.create(),
                event -> openMovementDialog(input, MovementType.IN));
        move.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_SUCCESS);
        Button edit = new Button("Ubah", VaadinIcon.EDIT.create(), event -> openInputDialog(input));
        edit.addThemeVariants(ButtonVariant.LUMO_SMALL);
        Button delete = new Button(HAPUS, VaadinIcon.TRASH.create(), event -> openDeleteInputDialog(input));
        delete.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_ERROR);
        for (Button button : new Button[]{move, edit, delete}) {
            button.getStyle().set(CURSOR, POINTER);
        }
        HorizontalLayout actions = new HorizontalLayout(move, edit, delete);
        actions.setPadding(false);
        actions.setSpacing(true);
        return actions;
    }

    // ---------- Panel riwayat ----------

    private void buildHistoryPanel() {
        movementSearchField.setPlaceholder("Cari nama item / catatan...");
        movementSearchField.setPrefixComponent(VaadinIcon.SEARCH.create());
        movementSearchField.setClearButtonVisible(true);
        movementSearchField.setValueChangeMode(ValueChangeMode.LAZY);
        movementSearchField.setValueChangeTimeout(300);
        movementSearchField.setWidth("260px");
        movementSearchField.addValueChangeListener(event -> refreshAll());

        typeFilterSelect.setItems(MovementTypeFilter.values());
        typeFilterSelect.setItemLabelGenerator(MovementTypeFilter::getLabel);
        typeFilterSelect.setValue(MovementTypeFilter.ALL);
        typeFilterSelect.setWidth("190px");
        typeFilterSelect.addValueChangeListener(event -> refreshAll());

        sortSelect.setItems(SortOption.values());
        sortSelect.setItemLabelGenerator(SortOption::getLabel);
        sortSelect.setValue(SortOption.NEWEST_FIRST);
        sortSelect.setWidth("200px");
        sortSelect.addValueChangeListener(event -> refreshAll());

        Button reloadButton = new Button("Muat Ulang", VaadinIcon.REFRESH.create(), event -> refreshAll());
        reloadButton.getStyle().set(CURSOR, POINTER);

        HorizontalLayout toolbar = new HorizontalLayout(movementSearchField, typeFilterSelect, sortSelect,
                reloadButton);
        toolbar.setWidthFull();
        toolbar.setPadding(false);
        toolbar.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.BASELINE);
        toolbar.getStyle().set(FLEX_WRAP, "wrap");

        historyPanel.setPadding(false);
        historyPanel.setSpacing(true);
        historyPanel.setSizeFull();
        historyPanel.add(toolbar, movementStatus, movementGrid);
        historyPanel.expand(movementGrid);
    }

    private void configureMovementGrid() {
        movementGrid.addColumn(e -> e.movement().getId()).setHeader("ID").setKey("id").setAutoWidth(true)
                .setFlexGrow(0);
        movementGrid.addColumn(AgriStockUseCase.MovementEntry::inputName).setHeader("Item").setKey("item")
                .setFlexGrow(1);
        movementGrid.addComponentColumn(e -> createTypeBadge(e.movement())).setHeader("Tipe").setKey("type")
                .setAutoWidth(true)
                .setComparator(Comparator.comparing(e -> e.movement().getType()));
        movementGrid.addColumn(e -> presenter.formatQuantity(e.movement().getQuantity(), e.unit()))
                .setHeader(JUMLAH).setKey("quantity").setAutoWidth(true)
                .setComparator(Comparator.comparingInt(e -> e.movement().getQuantity()));
        movementGrid.addColumn(e -> e.movement().getNote() == null ? "-" : e.movement().getNote())
                .setHeader("Catatan").setKey("note").setFlexGrow(1);
        movementGrid.addComponentColumn(this::createProofPreview).setHeader("Bukti").setKey("proof")
                .setAutoWidth(true).setFlexGrow(0).setSortable(false);
        movementGrid.addColumn(e -> presenter.formatDateTime(e.movement().getCreatedAt()))
                .setHeader("Waktu").setKey("createdAt").setAutoWidth(true)
                .setComparator(Comparator.comparing(e -> e.movement().getCreatedAt()));
        movementGrid.addComponentColumn(this::createMovementActions).setHeader("Tindakan").setKey("actions")
                .setAutoWidth(true).setFlexGrow(0).setSortable(false);
        movementGrid.setSizeFull();
        movementGrid.setMinHeight("320px");
        GridStyles.apply(movementGrid);
    }

    private Span createTypeBadge(AgriMovement movement) {
        boolean in = movement.getType() == MovementType.IN;
        return badge(movement.getType().getLabel(), in ? "#D1FAE5" : COLOR_FEE2E2, in ? "#065F46" : COLOR_991B1B);
    }

    private Component createProofPreview(AgriStockUseCase.MovementEntry entry) {
        String proof = entry.movement().getProofPath();
        if (proof == null || proof.isBlank()) {
            return new Span("-");
        }
        return ImagePreviewDialog.clickableThumbnail("/uploads/" + proof,
                "Bukti pergerakan #" + entry.movement().getId(), "40px");
    }

    private Component createMovementActions(AgriStockUseCase.MovementEntry entry) {
        Button delete = new Button(HAPUS, VaadinIcon.TRASH.create(), event -> openDeleteMovementDialog(entry));
        delete.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_ERROR);
        delete.getStyle().set(CURSOR, POINTER);
        return delete;
    }

    // ---------- Refresh ----------

    private void refreshAll() {
        User user = requireUser();

        List<AgriInput> inputs = stockUseCase.listInputs(searchField.getValue());
        inputGrid.setItems(inputs);
        AgriStockUseCase.Summary summary = stockUseCase.getSummary();
        totalTypes.setText(String.valueOf(summary.totalTypes()));
        totalUnits.setText(String.format(Locale.US, "%,d", summary.totalUnits()));
        lowStock.setText(String.valueOf(summary.lowStock()));
        nearExpiry.setText(String.valueOf(summary.nearExpiry()));
        if (summary.totalTypes() == 0) {
            inputStatus.setText("Katalog masih kosong. Mulai dengan menambah item atau gunakan Generate AI.");
        } else if (inputs.isEmpty()) {
            inputStatus.setText("Tidak ada item yang cocok dengan pencarian.");
        } else {
            inputStatus.setText("Menampilkan " + inputs.size() + " dari " + summary.totalTypes() + " item");
        }
        inputStatus.getStyle().set(COLOR, COLOR_4B5563).set(FONT_SIZE, "0.9rem");

        List<AgriStockUseCase.MovementEntry> movements = stockUseCase.listMovements(user.getId(),
                movementSearchField.getValue(), typeFilterSelect.getValue(), sortSelect.getValue());
        movementGrid.setItems(movements);
        movementStatus.setText(movements.isEmpty()
                ? "Belum ada pergerakan stok yang cocok."
                : "Menampilkan " + movements.size() + " pergerakan milik kamu");
        movementStatus.getStyle().set(COLOR, COLOR_4B5563).set(FONT_SIZE, "0.9rem");
    }

    // ---------- Dialog tambah / ubah item ----------

    private void openInputDialog(AgriInput existing) {
        boolean editing = existing != null;
        TextField nameField = new TextField("Nama");
        nameField.setWidthFull();
        nameField.setId("input-name");
        TextField categoryField = new TextField(KATEGORI);
        categoryField.setWidthFull();
        categoryField.setId("input-category");
        categoryField.setHelperText("Contoh: Benih, Pupuk, Pestisida, Perlengkapan");
        TextField unitField = new TextField("Satuan");
        unitField.setWidthFull();
        unitField.setId("input-unit");
        unitField.setHelperText("Contoh: sak, kg, liter, botol, pak, roll");
        IntegerField stockField = new IntegerField("Stok");
        stockField.setWidthFull();
        stockField.setMin(0);
        stockField.setId("input-stock");
        IntegerField minStockField = new IntegerField("Stok Minimum");
        minStockField.setWidthFull();
        minStockField.setMin(0);
        minStockField.setId("input-min-stock");
        DatePicker expiryField = new DatePicker("Tanggal Kedaluwarsa (opsional)");
        expiryField.setWidthFull();
        expiryField.setId("input-expiry");
        if (editing) {
            nameField.setValue(existing.getName());
            categoryField.setValue(existing.getCategory());
            unitField.setValue(existing.getUnit());
            stockField.setValue(existing.getStock());
            minStockField.setValue(existing.getMinStock());
            expiryField.setValue(existing.getExpiryDate());
        } else {
            stockField.setValue(0);
            minStockField.setValue(0);
        }

        AtomicReference<String> pendingName = new AtomicReference<>();
        AtomicReference<byte[]> pendingData = new AtomicReference<>();
        Upload upload = imageUpload(pendingName, pendingData);

        Dialog dialog = new Dialog();
        ProgressBar loadingBar = new ProgressBar();
        Button saveButton = new Button("Simpan", VaadinIcon.CHECK.create());
        saveButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveButton.addClickListener(event -> {
            loadingBar.setVisible(true);
            saveButton.setEnabled(false);
            String newImage = null;
            try {
                if (pendingName.get() != null && pendingData.get() != null) {
                    newImage = fileStorage.store("inputs", pendingName.get(),
                            new ByteArrayInputStream(pendingData.get()));
                }
                AgriInput saved;
                if (editing) {
                    saved = stockUseCase.updateInput(existing.getId(), new AgriStockUseCase.InputData(
                            nameField.getValue(), categoryField.getValue(), unitField.getValue(),
                            stockField.getValue(), minStockField.getValue(), expiryField.getValue(), newImage));
                    deleteReplacedImage(existing, newImage);
                    showSuccess(presenter.showInputUpdated(saved));
                } else {
                    saved = stockUseCase.addInput(nameField.getValue(), categoryField.getValue(),
                            unitField.getValue(), stockField.getValue(), minStockField.getValue(),
                            expiryField.getValue(), newImage);
                    showSuccess(presenter.showInputAdded(saved));
                }
                dialog.close();
                refreshAll();
            } catch (DomainException | IOException ex) {
                deleteQuietly(newImage);
                loadingBar.setVisible(false);
                saveButton.setEnabled(true);
                showError(presenter.showValidationError(ex.getMessage()));
            }
        });
        Button cancelButton = new Button(BATAL, VaadinIcon.CLOSE.create(), event -> dialog.close());

        VerticalLayout body = new VerticalLayout(nameField, categoryField, unitField, stockField, minStockField,
                expiryField, new Span(imageFieldLabel(editing)), upload);
        body.setPadding(false);
        body.setSpacing(true);
        ModalDialogs.build(dialog, inputDialogTitle(existing),
                ModalDialogs.Tone.PRIMARY, loadingBar, body, cancelButton, saveButton);
        dialog.open();
    }

    private static String imageFieldLabel(boolean editing) {
        return editing ? "Ganti gambar (opsional)" : "Gambar item (opsional)";
    }

    private static String inputDialogTitle(AgriInput existing) {
        return existing != null ? "Mengubah Item #" + existing.getId() : "Menambah Item";
    }

    /** Menghapus gambar lama setelah gambar baru berhasil tersimpan. */
    private void deleteReplacedImage(AgriInput existing, String newImage) throws IOException {
        if (newImage != null && existing.getImagePath() != null) {
            fileStorage.delete(existing.getImagePath());
        }
    }

    private void openDeleteInputDialog(AgriInput input) {
        Dialog dialog = new Dialog();
        ProgressBar loadingBar = new ProgressBar();

        Span message = new Span("Hapus item berikut? Tindakan ini tidak dapat dibatalkan.");
        Span detail = new Span(presenter.formatInputLine(input));
        detail.getStyle().set(DISPLAY, BLOCK).set(MARGIN_TOP, "0.5rem").set(FONT_WEIGHT, "600");
        Div body = new Div(message, detail);

        Button confirmButton = new Button(HAPUS, VaadinIcon.TRASH.create());
        confirmButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        confirmButton.addClickListener(event -> {
            loadingBar.setVisible(true);
            confirmButton.setEnabled(false);
            try {
                AgriInput deleted = stockUseCase.deleteInput(input.getId());
                fileStorage.delete(deleted.getImagePath());
                showSuccess(presenter.showInputDeleted(deleted));
                dialog.close();
                refreshAll();
            } catch (DomainException | IOException ex) {
                loadingBar.setVisible(false);
                confirmButton.setEnabled(true);
                showError(presenter.showValidationError(ex.getMessage()));
            }
        });
        Button cancelButton = new Button(BATAL, VaadinIcon.CLOSE.create(), event -> dialog.close());
        ModalDialogs.build(dialog, "Menghapus Item", ModalDialogs.Tone.DANGER, loadingBar, body,
                cancelButton, confirmButton);
        dialog.open();
    }

    // ---------- Dialog pergerakan ----------

    private void openMovementDialog(AgriInput preselected, MovementType presetType) {
        Select<AgriInput> inputSelect = new Select<>();
        inputSelect.setLabel("Item");
        inputSelect.setItems(stockUseCase.listInputs(null));
        inputSelect.setItemLabelGenerator(i -> i.getName() + " (stok " + presenter.formatQuantity(i.getStock(),
                i.getUnit()) + ")");
        inputSelect.setWidthFull();
        inputSelect.setId("movement-input");
        if (preselected != null) {
            inputSelect.setValue(stockUseCase.listInputs(null).stream()
                    .filter(i -> i.getId().equals(preselected.getId())).findFirst().orElse(null));
        }
        Select<MovementType> typeSelect = new Select<>();
        typeSelect.setLabel("Tipe");
        typeSelect.setItems(MovementType.values());
        typeSelect.setItemLabelGenerator(MovementType::getLabel);
        typeSelect.setValue(presetType);
        typeSelect.setWidthFull();
        typeSelect.setId("movement-type");
        IntegerField quantityField = new IntegerField(JUMLAH);
        quantityField.setWidthFull();
        quantityField.setMin(1);
        quantityField.setId("movement-quantity");
        TextArea noteField = new TextArea("Catatan (opsional)");
        noteField.setWidthFull();
        noteField.setMaxLength(500);
        noteField.setId("movement-note");

        AtomicReference<String> pendingName = new AtomicReference<>();
        AtomicReference<byte[]> pendingData = new AtomicReference<>();
        Upload upload = imageUpload(pendingName, pendingData);

        Dialog dialog = new Dialog();
        ProgressBar loadingBar = new ProgressBar();
        Button saveButton = new Button("Simpan", VaadinIcon.CHECK.create());
        saveButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveButton.addClickListener(event -> {
            loadingBar.setVisible(true);
            saveButton.setEnabled(false);
            String proof = null;
            try {
                User user = requireUser();
                AgriInput selected = inputSelect.getValue();
                Integer inputId = selected == null ? null : selected.getId();
                if (pendingName.get() != null && pendingData.get() != null) {
                    proof = fileStorage.store("proofs", pendingName.get(),
                            new ByteArrayInputStream(pendingData.get()));
                }
                AgriMovement movement = stockUseCase.recordMovement(user.getId(), inputId, typeSelect.getValue(),
                        quantityField.getValue(), noteField.getValue(), proof);
                AgriInput updated = stockUseCase.getInput(inputId);
                showSuccess(presenter.showMovementRecorded(movement, updated));
                dialog.close();
                refreshAll();
            } catch (DomainException | IOException ex) {
                deleteQuietly(proof);
                loadingBar.setVisible(false);
                saveButton.setEnabled(true);
                showError(presenter.showValidationError(ex.getMessage()));
            }
        });
        Button cancelButton = new Button(BATAL, VaadinIcon.CLOSE.create(), event -> dialog.close());

        VerticalLayout body = new VerticalLayout(inputSelect, typeSelect, quantityField, noteField,
                new Span("Bukti foto (opsional)"), upload);
        body.setPadding(false);
        body.setSpacing(true);
        ModalDialogs.build(dialog, "Catat Pergerakan Stok", ModalDialogs.Tone.PRIMARY, loadingBar, body,
                cancelButton, saveButton);
        dialog.open();
    }

    private void openDeleteMovementDialog(AgriStockUseCase.MovementEntry entry) {
        Dialog dialog = new Dialog();
        ProgressBar loadingBar = new ProgressBar();

        Span message = new Span("Hapus pergerakan berikut? Stok item akan dikembalikan seperti sebelum pergerakan ini.");
        Span detail = new Span(presenter.formatMovementLine(entry.movement(), entry.inputName(), entry.unit()));
        detail.getStyle().set(DISPLAY, BLOCK).set(MARGIN_TOP, "0.5rem").set(FONT_WEIGHT, "600");
        Div body = new Div(message, detail);

        Button confirmButton = new Button(HAPUS, VaadinIcon.TRASH.create());
        confirmButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        confirmButton.addClickListener(event -> {
            loadingBar.setVisible(true);
            confirmButton.setEnabled(false);
            try {
                User user = requireUser();
                AgriMovement deleted = stockUseCase.deleteMovement(user.getId(), entry.movement().getId());
                fileStorage.delete(deleted.getProofPath());
                showSuccess(presenter.showMovementDeleted(deleted, entry.inputName(), entry.unit()));
                dialog.close();
                refreshAll();
            } catch (DomainException | IOException ex) {
                loadingBar.setVisible(false);
                confirmButton.setEnabled(true);
                showError(presenter.showValidationError(ex.getMessage()));
            }
        });
        Button cancelButton = new Button(BATAL, VaadinIcon.CLOSE.create(), event -> dialog.close());
        ModalDialogs.build(dialog, "Menghapus Pergerakan", ModalDialogs.Tone.DANGER, loadingBar, body,
                cancelButton, confirmButton);
        dialog.open();
    }

    // ---------- Generate AI ----------

    /** Hasil proses AI di thread latar: berisi daftar rekomendasi atau pesan error. */
    private record AiOutcome(List<AiGeneratedAgriRecommendation> items, String error) {
    }

    private void openAiDialog() {
        TextArea promptField = new TextArea("Permintaan rekomendasi");
        promptField.setWidthFull();
        promptField.setMinHeight("120px");
        promptField.setMaxLength(2000);
        promptField.setId("ai-prompt");
        promptField.setPlaceholder("Contoh: Rekomendasi pengadaan bulan ini untuk stok menipis");

        Grid<AiGeneratedAgriRecommendation> preview = new Grid<>();
        preview.addColumn(AiGeneratedAgriRecommendation::name).setHeader("Nama").setFlexGrow(1);
        preview.addColumn(AiGeneratedAgriRecommendation::category).setHeader(KATEGORI).setAutoWidth(true);
        preview.addColumn(item -> presenter.formatQuantity(item.suggestedQuantity(), item.unit()))
                .setHeader(JUMLAH).setAutoWidth(true);
        preview.addColumn(AiGeneratedAgriRecommendation::reason).setHeader("Alasan").setFlexGrow(1);
        preview.setAllRowsVisible(true);
        preview.setVisible(false);
        GridStyles.apply(preview);

        Span previewCaption = new Span("Preview hasil AI (periksa dulu sebelum diterapkan)");
        previewCaption.getStyle().set(FONT_WEIGHT, "600");
        previewCaption.setVisible(false);

        Dialog dialog = new Dialog();
        ProgressBar loadingBar = new ProgressBar();
        Button processButton = new Button("Proses AI", VaadinIcon.MAGIC.create());
        processButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Button applyButton = new Button("Terapkan", VaadinIcon.CHECK.create());
        applyButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS);
        applyButton.setEnabled(false);
        Button cancelButton = new Button(BATAL, VaadinIcon.CLOSE.create(), event -> dialog.close());

        AtomicReference<List<AiGeneratedAgriRecommendation>> generated = new AtomicReference<>(List.of());

        processButton.addClickListener(event -> {
            UI ui = UI.getCurrent();
            String prompt = promptField.getValue();
            loadingBar.setVisible(true);
            processButton.setEnabled(false);
            applyButton.setEnabled(false);
            // Tanpa @Push: polling singkat agar hasil dari thread latar tampil, UI thread tidak diblokir.
            ui.setPollInterval(300);
            CompletableFuture
                    .supplyAsync(() -> runAi(prompt))
                    .thenAccept(outcome -> ui.access(() -> {
                        ui.setPollInterval(-1);
                        loadingBar.setVisible(false);
                        processButton.setEnabled(true);
                        if (outcome.error() != null) {
                            showError(outcome.error());
                            return;
                        }
                        generated.set(outcome.items());
                        preview.setItems(outcome.items());
                        preview.setVisible(true);
                        previewCaption.setVisible(true);
                        applyButton.setEnabled(true);
                    }));
        });

        applyButton.addClickListener(event -> {
            loadingBar.setVisible(true);
            applyButton.setEnabled(false);
            try {
                User user = requireUser();
                AgriAiUseCase.ApplyResult result = aiUseCase.applyRecommendations(user.getId(), generated.get());
                showSuccess(presenter.showAiApplySuccess(result.restocked(), result.created()));
                dialog.close();
                refreshAll();
            } catch (DomainException ex) {
                loadingBar.setVisible(false);
                applyButton.setEnabled(true);
                showError(presenter.showValidationError(ex.getMessage()));
            }
        });

        VerticalLayout body = new VerticalLayout(
                new Span("Tulis permintaan rekomendasi; AI membaca data stok saat ini lalu menyarankan pengadaan."),
                promptField, previewCaption, preview);
        body.setPadding(false);
        body.setSpacing(true);
        ModalDialogs.build(dialog, "Rekomendasi Pengadaan dengan AI", ModalDialogs.Tone.PRIMARY, loadingBar, body,
                cancelButton, processButton, applyButton);
        dialog.open();
    }

    /** Dijalankan di thread latar: tidak boleh menyentuh komponen Vaadin / VaadinSession. */
    private AiOutcome runAi(String prompt) {
        try {
            return new AiOutcome(aiUseCase.generateRecommendations(prompt), null);
        } catch (DomainException ex) {
            return new AiOutcome(List.of(), presenter.showValidationError(ex.getMessage()));
        } catch (RuntimeException ex) {
            return new AiOutcome(List.of(), "Terjadi kesalahan saat memproses AI");
        }
    }

    // ---------- Util UI ----------

    private Upload imageUpload(AtomicReference<String> pendingName, AtomicReference<byte[]> pendingData) {
        Upload upload = new Upload(UploadHandler.inMemory((metadata, data) -> {
            pendingName.set(metadata.fileName());
            pendingData.set(data);
        }));
        upload.setAcceptedMimeTypes("image/png", "image/jpeg", "image/webp");
        upload.setAcceptedFileExtensions(".png", ".jpg", ".jpeg", ".webp");
        upload.setMaxFiles(1);
        upload.setMaxFileSize((int) MAX_UPLOAD_BYTES);
        upload.setWidthFull();
        return upload;
    }

    private void deleteQuietly(String relativePath) {
        try {
            fileStorage.delete(relativePath);
        } catch (IOException ignored) {
            // abaikan: file sementara gagal dibersihkan tidak boleh menutupi pesan error utama
        }
    }

    private void showSuccess(String message) {
        Notification n = Notification.show(message, 3000, Notification.Position.BOTTOM_START);
        n.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }

    private void showError(String message) {
        Notification n = Notification.show(message, 4000, Notification.Position.BOTTOM_START);
        n.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }
}
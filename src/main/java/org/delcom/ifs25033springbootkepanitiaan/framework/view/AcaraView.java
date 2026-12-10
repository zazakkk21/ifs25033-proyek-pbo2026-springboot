package org.delcom.ifs25033springbootkepanitiaan.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.streams.UploadHandler;
import com.vaadin.flow.component.upload.Upload;
import org.delcom.ifs25033springbootkepanitiaan.adapter.presenter.AcaraPresenter;
import org.delcom.ifs25033springbootkepanitiaan.adapter.storage.FileStorage;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Acara;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.AcaraSortOption;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.RingkasanAcara;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.User;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.DomainException;
import org.delcom.ifs25033springbootkepanitiaan.framework.auth.AuthSession;
import org.delcom.ifs25033springbootkepanitiaan.usecase.AcaraUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicReference;
import java.time.Clock;
import java.time.LocalDate;

/**
 * Dashboard dan pengelolaan acara milik pengguna yang sedang masuk.
 */
@Route(value = "", layout = MainLayout.class)
@PageTitle("Acara Saya")
public class AcaraView extends VerticalLayout {
    private static final Logger LOGGER = LoggerFactory.getLogger(AcaraView.class);
    private static final int MAX_COVER_SIZE_BYTES = 2 * 1024 * 1024;

    private final AcaraUseCase acaraUseCase;
    private final Clock clock;
    private final FileStorage fileStorage;
    private final AcaraPresenter presenter = new AcaraPresenter();

    private final Grid<Acara> grid = new Grid<>(Acara.class, false);
    private final TextField searchField = new TextField();
    private final Select<AcaraSortOption> sortSelect = new Select<>();
    private final Paragraph statusLabel = new Paragraph();
    private final Span emptyState = new Span("- Data acara belum tersedia!");
    private final Span totalAcara = new Span("0");
    private final Span totalItem = new Span("0");
    private final Span itemBelumSelesai = new Span("0");
    private final Span acaraMendekati = new Span("0");

    public AcaraView(AcaraUseCase acaraUseCase, Clock clock, FileStorage fileStorage) {
        this.acaraUseCase = acaraUseCase;
        this.clock = clock;
        this.fileStorage = fileStorage;

        setSizeFull();
        setPadding(false);
        setSpacing(false);
        getStyle()
                .set("background", "#F3F4F6")
                .set("padding", "0.75rem")
                .set("min-height", "0")
                .set("box-sizing", "border-box");

        H1 title = new H1("Acara Saya");
        title.getStyle()
                .set("margin", "0")
                .set("font-size", "1.45rem")
                .set("line-height", "1.2");

        statusLabel.getStyle()
                .set("margin", "0")
                .set("font-size", "0.875rem")
                .set("color", "#4B5563");

        configureGrid();
        configureToolbar();

        Div card = PageCard.wrap(title, buildSummaryCards(), buildToolbar(), statusLabel, grid);
        add(card);
        expand(card);
        card.getStyle().set("min-height", "0");
        loadAcara();
    }

    private User requireUser() {
        return AuthSession.currentUser().orElseThrow();
    }

    private HorizontalLayout buildSummaryCards() {
        HorizontalLayout summary = new HorizontalLayout(
                createSummaryCard("Total Acara", totalAcara, "#DBEAFE", "#1D4ED8", "#1E40AF"),
                createSummaryCard("Total Item Rundown", totalItem, "#EDE9FE", "#7C3AED", "#5B21B6"),
                createSummaryCard("Item Belum Selesai", itemBelumSelesai, "#FEF3C7", "#92400E", "#92400E"),
                createSummaryCard("Acara Mendekati (7 hari)", acaraMendekati, "#DCFCE7", "#15803D", "#166534")
        );
        summary.setWidthFull();
        summary.setSpacing(true);
        summary.getStyle().set("align-items", "stretch");
        return summary;
    }

    private Div createSummaryCard(String label, Span value, String background, String accent, String valueColor) {
        Span caption = new Span(label);
        caption.getStyle()
                .set("display", "block")
                .set("font-size", "0.8rem")
                .set("font-weight", "500")
                .set("color", accent);

        value.getStyle()
                .set("display", "block")
                .set("margin-top", "0.15rem")
                .set("font-size", "1.35rem")
                .set("font-weight", "700")
                .set("line-height", "1.1")
                .set("color", valueColor);

        Div card = new Div(caption, value);
        card.getStyle()
                .set("flex", "1")
                .set("min-width", "0")
                .set("background", background)
                .set("border", "1px solid " + accent)
                .set("border-left", "4px solid " + accent)
                .set("border-radius", "10px")
                .set("padding", "0.55rem 0.85rem")
                .set("box-sizing", "border-box");
        return card;
    }

    private void configureGrid() {
        grid.addComponentColumn(this::createCoverPreview)
                .setHeader("Cover")
                .setKey("cover")
                .setAutoWidth(true)
                .setFlexGrow(0)
                .setSortable(false);

        grid.addColumn(Acara::getNama)
                .setHeader("Nama")
                .setKey("nama")
                .setFlexGrow(1)
                .setSortable(false);

        grid.addColumn(acara -> presenter.formatTanggal(acara.getTanggal()))
                .setHeader("Tanggal")
                .setKey("tanggal")
                .setAutoWidth(true)
                .setSortable(false);

        grid.addColumn(acara -> acara.getLokasi() == null || acara.getLokasi().isBlank()
                        ? "-"
                        : acara.getLokasi())
                .setHeader("Lokasi")
                .setKey("lokasi")
                .setAutoWidth(true)
                .setSortable(false);

        grid.addColumn(acara -> truncateDescription(acara.getDeskripsi()))
                .setHeader("Deskripsi")
                .setKey("deskripsi")
                .setFlexGrow(1)
                .setSortable(false);

        grid.addComponentColumn(this::createDetailButton)
                .setHeader("Detail")
                .setKey("detail")
                .setAutoWidth(true)
                .setFlexGrow(0)
                .setSortable(false);

        grid.addComponentColumn(this::createActionButtons)
                .setHeader("Aksi")
                .setKey("aksi")
                .setAutoWidth(true)
                .setFlexGrow(0)
                .setSortable(false);

        grid.setEmptyStateComponent(emptyState);
        grid.addItemDoubleClickListener(event -> openEditDialog(event.getItem()));
        grid.setSizeFull();
        GridStyles.apply(grid);
    }

    private Component createCoverPreview(Acara acara) {
        if (acara.getCoverPath() == null || acara.getCoverPath().isBlank()) {
            Icon placeholder = VaadinIcon.CALENDAR.create();
            placeholder.setSize("32px");
            placeholder.getStyle().set("color", "#94A3B8");
            return placeholder;
        }
        return ImagePreviewDialog.clickableThumbnail(
                "/uploads/" + acara.getCoverPath(),
                "Cover acara",
                "48px"
        );
    }

    private Button createDetailButton(Acara acara) {
        Button detail = new Button("Detail", VaadinIcon.EYE.create(), event ->
                UI.getCurrent().navigate(AcaraDetailView.class, acara.getId())
        );
        detail.getElement().setAttribute("title", "Lihat detail");
        return detail;
    }

    private HorizontalLayout createActionButtons(Acara acara) {
        Button editButton = new Button("Ubah", VaadinIcon.EDIT.create(), event -> openEditDialog(acara));
        editButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
        editButton.getElement().setAttribute("title", "Ubah acara");

        Button deleteButton = new Button("Hapus", VaadinIcon.TRASH.create(), event -> openDeleteDialog(acara));
        deleteButton.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY_INLINE);
        deleteButton.getElement().setAttribute("title", "Hapus acara");
        return new HorizontalLayout(editButton, deleteButton);
    }

    private String truncateDescription(String description) {
        if (description == null || description.isBlank()) {
            return "-";
        }
        return description.length() > 80 ? description.substring(0, 77) + "..." : description;
    }

    private void configureToolbar() {
        searchField.setPlaceholder("Cari nama acara");
        searchField.setPrefixComponent(VaadinIcon.SEARCH.create());
        searchField.setClearButtonVisible(true);
        searchField.setWidthFull();
        searchField.setValueChangeMode(ValueChangeMode.LAZY);
        searchField.addValueChangeListener(event -> {
            if (event.isFromClient()) {
                loadAcara();
            }
        });

        sortSelect.setItems(AcaraSortOption.values());
        sortSelect.setItemLabelGenerator(AcaraSortOption::label);
        sortSelect.setValue(AcaraSortOption.TERBARU);
        sortSelect.setWidth("14rem");
        sortSelect.setAriaLabel("Urutkan acara");
        sortSelect.addValueChangeListener(event -> {
            if (event.isFromClient()) {
                loadAcara();
            }
        });
    }

    private HorizontalLayout buildToolbar() {
        Button addButton = new Button("Tambah Acara", VaadinIcon.PLUS.create(), event -> openAddDialog());
        addButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        addButton.getStyle().set("cursor", "pointer");

        HorizontalLayout toolbar = new HorizontalLayout(searchField, sortSelect, addButton);
        toolbar.setWidthFull();
        toolbar.setAlignItems(Alignment.END);
        toolbar.setFlexGrow(1, searchField);
        return toolbar;
    }

    private void openAddDialog() {
        TextField namaField = new TextField("Nama");
        namaField.setWidthFull();
        namaField.setMaxLength(300);

        DatePicker tanggalField = new DatePicker("Tanggal");
        tanggalField.setLocale(Locale.forLanguageTag("id-ID"));
        tanggalField.setValue(LocalDate.now(clock));
        tanggalField.setWidthFull();

        TextField lokasiField = new TextField("Lokasi");
        lokasiField.setWidthFull();
        lokasiField.setMaxLength(300);

        TextArea deskripsiField = new TextArea("Deskripsi");
        deskripsiField.setWidthFull();
        deskripsiField.setHeight("8rem");
        deskripsiField.setMaxLength(5000);

        AtomicReference<String> pendingCoverName = new AtomicReference<>();
        AtomicReference<byte[]> pendingCoverData = new AtomicReference<>();
        Image coverPreview = createCoverPreviewImage();
        Upload upload = imageUpload(pendingCoverName, pendingCoverData, coverPreview, null);

        Dialog dialog = new Dialog();
        ProgressBar loadingBar = createLoadingBar();
        Button saveButton = new Button("Simpan", VaadinIcon.CHECK.create());
        saveButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Button cancelButton = new Button("Batal", VaadinIcon.CLOSE.create(), event -> dialog.close());

        saveButton.addClickListener(event -> {
            setDialogBusy(true, loadingBar, saveButton, cancelButton);
            String storedCoverPath = null;
            try {
                User user = requireUser();
                if (pendingCoverName.get() != null && pendingCoverData.get() != null) {
                    storedCoverPath = fileStorage.store(
                            "covers/acara",
                            pendingCoverName.get(),
                            new ByteArrayInputStream(pendingCoverData.get())
                    );
                }

                Acara acara = acaraUseCase.addAcara(
                        user.getId(),
                        namaField.getValue(),
                        tanggalField.getValue(),
                        lokasiField.getValue(),
                        deskripsiField.getValue()
                );
                if (storedCoverPath != null) {
                    acaraUseCase.updateAcaraForUser(
                            user.getId(), acara.getId(), null, null, null, null, storedCoverPath, false
                    );
                }
                dialog.close();
                loadAcara();
                showSuccess("Acara berhasil ditambahkan.");
            } catch (DomainException ex) {
                deleteCoverQuietly(storedCoverPath);
                setDialogBusy(false, loadingBar, saveButton, cancelButton);
                showError(ex.getMessage());
            } catch (IOException ex) {
                deleteCoverQuietly(storedCoverPath);
                setDialogBusy(false, loadingBar, saveButton, cancelButton);
                showError("Cover acara gagal disimpan.");
            }
        });

        VerticalLayout body = new VerticalLayout(
                namaField,
                tanggalField,
                lokasiField,
                deskripsiField,
                new Span("Cover (opsional)"),
                upload,
                coverPreview
        );
        body.setPadding(false);
        body.setSpacing(true);
        buildDialog(dialog, "Tambah Acara", DialogTone.PRIMARY, loadingBar, body, cancelButton, saveButton);
        dialog.open();
    }

    private void openEditDialog(Acara acara) {
        TextField namaField = new TextField("Nama");
        namaField.setValue(acara.getNama());
        namaField.setWidthFull();
        namaField.setMaxLength(300);

        DatePicker tanggalField = new DatePicker("Tanggal");
        tanggalField.setLocale(Locale.forLanguageTag("id-ID"));
        tanggalField.setValue(acara.getTanggal());
        tanggalField.setWidthFull();

        TextField lokasiField = new TextField("Lokasi");
        lokasiField.setValue(acara.getLokasi() == null ? "" : acara.getLokasi());
        lokasiField.setWidthFull();
        lokasiField.setMaxLength(300);

        TextArea deskripsiField = new TextArea("Deskripsi");
        deskripsiField.setValue(acara.getDeskripsi() == null ? "" : acara.getDeskripsi());
        deskripsiField.setWidthFull();
        deskripsiField.setHeight("8rem");
        deskripsiField.setMaxLength(5000);

        AtomicReference<String> pendingCoverName = new AtomicReference<>();
        AtomicReference<byte[]> pendingCoverData = new AtomicReference<>();
        Image coverPreview = createCoverPreviewImage();
        boolean hasCover = acara.getCoverPath() != null && !acara.getCoverPath().isBlank();
        if (hasCover) {
            coverPreview.setSrc("/uploads/" + acara.getCoverPath());
            coverPreview.setAlt("Cover acara");
            coverPreview.setVisible(true);
        }
        Checkbox clearCover = new Checkbox("Hapus cover");
        clearCover.setVisible(hasCover);
        Upload upload = imageUpload(pendingCoverName, pendingCoverData, coverPreview, clearCover);

        Dialog dialog = new Dialog();
        ProgressBar loadingBar = createLoadingBar();
        Button saveButton = new Button("Simpan", VaadinIcon.CHECK.create());
        saveButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Button cancelButton = new Button("Batal", VaadinIcon.CLOSE.create(), event -> dialog.close());

        saveButton.addClickListener(event -> {
            setDialogBusy(true, loadingBar, saveButton, cancelButton);
            String newCoverPath = null;
            try {
                User user = requireUser();
                if (!clearCover.getValue()
                        && pendingCoverName.get() != null
                        && pendingCoverData.get() != null) {
                    newCoverPath = fileStorage.store(
                            "covers/acara",
                            pendingCoverName.get(),
                            new ByteArrayInputStream(pendingCoverData.get())
                    );
                }

                acaraUseCase.updateAcaraForUser(
                        user.getId(),
                        acara.getId(),
                        namaField.getValue(),
                        tanggalField.getValue(),
                        lokasiField.getValue(),
                        deskripsiField.getValue(),
                        newCoverPath,
                        clearCover.getValue()
                );
                if (clearCover.getValue() || newCoverPath != null) {
                    deleteCoverQuietly(acara.getCoverPath());
                }
                dialog.close();
                loadAcara();
                showSuccess("Acara berhasil diperbarui.");
            } catch (DomainException ex) {
                deleteCoverQuietly(newCoverPath);
                setDialogBusy(false, loadingBar, saveButton, cancelButton);
                showError(ex.getMessage());
            } catch (IOException ex) {
                deleteCoverQuietly(newCoverPath);
                setDialogBusy(false, loadingBar, saveButton, cancelButton);
                showError("Cover acara gagal disimpan.");
            }
        });

        VerticalLayout body = new VerticalLayout(
                namaField,
                tanggalField,
                lokasiField,
                deskripsiField,
                clearCover,
                new Span("Ganti cover (opsional)"),
                upload,
                coverPreview
        );
        body.setPadding(false);
        body.setSpacing(true);
        buildDialog(dialog, "Ubah Acara", DialogTone.PRIMARY, loadingBar, body, cancelButton, saveButton);
        dialog.open();
    }

    private void openDeleteDialog(Acara acara) {
        Paragraph message = new Paragraph(
                "Yakin ingin menghapus acara \"" + acara.getNama()
                        + "\"? Seksi dan item rundown di dalamnya juga akan ikut terhapus."
        );
        message.getStyle().set("margin", "0");

        Dialog dialog = new Dialog();
        ProgressBar loadingBar = createLoadingBar();
        Button confirmButton = new Button("Hapus Acara", VaadinIcon.TRASH.create());
        confirmButton.addThemeVariants(ButtonVariant.LUMO_ERROR);
        Button cancelButton = new Button("Batal", VaadinIcon.CLOSE.create(), event -> dialog.close());

        confirmButton.addClickListener(event -> {
            setDialogBusy(true, loadingBar, confirmButton, cancelButton);
            try {
                User user = requireUser();
                Acara current = acaraUseCase.getAcaraForUser(user.getId(), acara.getId());
                String coverPath = current.getCoverPath();
                acaraUseCase.removeAcaraForUser(user.getId(), current.getId());
                deleteCoverQuietly(coverPath);
                dialog.close();
                loadAcara();
                showSuccess("Acara berhasil dihapus.");
            } catch (DomainException ex) {
                setDialogBusy(false, loadingBar, confirmButton, cancelButton);
                showError(ex.getMessage());
            }
        });

        buildDialog(
                dialog,
                "Konfirmasi Hapus Acara",
                DialogTone.WARNING,
                loadingBar,
                message,
                cancelButton,
                confirmButton
        );
        dialog.open();
    }

    private Upload imageUpload(
            AtomicReference<String> pendingCoverName,
            AtomicReference<byte[]> pendingCoverData,
            Image coverPreview,
            Checkbox clearCover
    ) {
        Upload upload = new Upload(UploadHandler.inMemory((metadata, data) -> {
            if (data.length > MAX_COVER_SIZE_BYTES || !isSupportedImage(metadata.fileName(), data)) {
                showError("Cover harus berupa gambar PNG, JPG, atau WEBP maksimal 2 MB.");
                return;
            }
            pendingCoverName.set(metadata.fileName());
            pendingCoverData.set(data);
            if (clearCover != null) {
                clearCover.setValue(false);
            }
            coverPreview.setSrc(
                    "data:" + imageMimeType(metadata.fileName()) + ";base64,"
                            + Base64.getEncoder().encodeToString(data)
            );
            coverPreview.setAlt("Pratinjau cover");
            coverPreview.setVisible(true);
        }));
        upload.setAcceptedMimeTypes("image/png", "image/jpeg", "image/webp");
        upload.setAcceptedFileExtensions(".png", ".jpg", ".jpeg", ".webp");
        upload.setMaxFileSize(MAX_COVER_SIZE_BYTES);
        upload.setMaxFiles(1);
        upload.setWidthFull();
        upload.addFileRejectedListener(event ->
                showError("Unggahan ditolak. Pilih gambar PNG, JPG, atau WEBP maksimal 2 MB.")
        );
        return upload;
    }

    private boolean isSupportedImage(String fileName, byte[] data) {
        if (fileName == null || data == null) {
            return false;
        }
        String normalized = fileName.toLowerCase(Locale.ROOT);
        if (normalized.endsWith(".png")) {
            return data.length >= 8
                    && data[0] == (byte) 0x89
                    && data[1] == 0x50
                    && data[2] == 0x4E
                    && data[3] == 0x47
                    && data[4] == 0x0D
                    && data[5] == 0x0A
                    && data[6] == 0x1A
                    && data[7] == 0x0A;
        }
        if (normalized.endsWith(".jpg") || normalized.endsWith(".jpeg")) {
            return data.length >= 3
                    && data[0] == (byte) 0xFF
                    && data[1] == (byte) 0xD8
                    && data[2] == (byte) 0xFF;
        }
        return normalized.endsWith(".webp")
                && data.length >= 12
                && data[0] == 'R'
                && data[1] == 'I'
                && data[2] == 'F'
                && data[3] == 'F'
                && data[8] == 'W'
                && data[9] == 'E'
                && data[10] == 'B'
                && data[11] == 'P';
    }

    private String imageMimeType(String fileName) {
        String normalized = fileName.toLowerCase(Locale.ROOT);
        if (normalized.endsWith(".png")) {
            return "image/png";
        }
        if (normalized.endsWith(".webp")) {
            return "image/webp";
        }
        return "image/jpeg";
    }

    private Image createCoverPreviewImage() {
        Image preview = new Image();
        preview.setAlt("Pratinjau cover");
        preview.setWidth("120px");
        preview.setHeight("80px");
        preview.getStyle()
                .set("object-fit", "cover")
                .set("border-radius", "6px");
        preview.setVisible(false);
        return preview;
    }

    private ProgressBar createLoadingBar() {
        ProgressBar loadingBar = new ProgressBar();
        loadingBar.setIndeterminate(true);
        loadingBar.setVisible(false);
        loadingBar.setWidthFull();
        return loadingBar;
    }

    private void setDialogBusy(boolean busy, ProgressBar loadingBar, Button... buttons) {
        loadingBar.setVisible(busy);
        for (Button button : buttons) {
            button.setEnabled(!busy);
        }
    }

    private enum DialogTone {
        PRIMARY,
        WARNING
    }

    private void buildDialog(
            Dialog dialog,
            String title,
            DialogTone tone,
            ProgressBar loadingBar,
            Component bodyContent,
            Button... footerButtons
    ) {
        Span headerTitle = new Span(title);
        headerTitle.getStyle()
                .set("color", "#FFFFFF")
                .set("font-size", "1.1rem")
                .set("font-weight", "600");

        Div header = new Div(headerTitle);
        header.getStyle()
                .set("background", tone == DialogTone.WARNING ? "#D97706" : "#2563EB")
                .set("padding", "0.85rem 1.25rem");

        HorizontalLayout footer = new HorizontalLayout(footerButtons);
        footer.setWidthFull();
        footer.setJustifyContentMode(JustifyContentMode.END);

        VerticalLayout shell = new VerticalLayout(header, bodyContent, loadingBar, footer);
        shell.setPadding(false);
        shell.setSpacing(true);
        shell.getStyle().set("gap", "0");
        bodyContent.getElement().getStyle().set("padding", "1rem 1.25rem");
        loadingBar.getStyle().set("margin", "0 1.25rem");
        footer.getStyle()
                .set("padding", "0.75rem 1.25rem")
                .set("border-top", "1px solid #E5E7EB");

        dialog.setWidth("540px");
        dialog.setMaxWidth("95vw");
        dialog.setResizable(false);
        dialog.setCloseOnOutsideClick(false);
        dialog.removeAll();
        dialog.add(shell);
    }

    private void deleteCoverQuietly(String coverPath) {
        if (coverPath == null || coverPath.isBlank()) {
            return;
        }
        try {
            fileStorage.delete(coverPath);
        } catch (IOException | IllegalArgumentException | SecurityException ex) {
            LOGGER.warn("Gagal menghapus berkas cover acara {}", coverPath, ex);
        }
    }

    private void showSuccess(String message) {
        Notification notification = Notification.show(message, 3000, Notification.Position.BOTTOM_START);
        notification.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }

    private void showError(String message) {
        Notification notification = Notification.show(message, 4000, Notification.Position.BOTTOM_START);
        notification.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }

    private void loadAcara() {
        User user = requireUser();
        String keyword = searchField.getValue() == null ? "" : searchField.getValue().trim();
        AcaraSortOption sort = sortSelect.getValue() == null
                ? AcaraSortOption.TERBARU
                : sortSelect.getValue();

        grid.setItems(acaraUseCase.listAcara(user.getId(), keyword, sort));
        updateSummary(user.getId());

        String title = keyword.isBlank()
                ? "Daftar Acara · " + sort.label()
                : "Hasil pencarian: \"" + keyword + "\" · " + sort.label();
        statusLabel.setText(title);
        if (grid.getListDataView().getItemCount() == 0) {
            statusLabel.setText(title + " — " + emptyState.getText().replaceFirst("^- ", ""));
        }
    }

    private void updateSummary(int userId) {
        RingkasanAcara summary = acaraUseCase.ringkasan(userId, LocalDate.now(clock));
        totalAcara.setText(String.valueOf(summary.totalAcara()));
        totalItem.setText(String.valueOf(summary.totalItem()));
        itemBelumSelesai.setText(String.valueOf(summary.itemBelumSelesai()));
        acaraMendekati.setText(String.valueOf(summary.acaraMendekati()));
    }
}

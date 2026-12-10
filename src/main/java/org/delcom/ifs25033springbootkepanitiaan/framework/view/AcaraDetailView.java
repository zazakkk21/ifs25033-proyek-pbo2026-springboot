package org.delcom.ifs25033springbootkepanitiaan.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.UIDetachedException;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.timepicker.TimePicker;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25033springbootkepanitiaan.adapter.presenter.AcaraPresenter;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Acara;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.AiGeneratedItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.KategoriItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.RundownItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.RundownStatusFilter;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Seksi;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.User;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.DomainException;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.EntityNotFoundException;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.ValidationException;
import org.delcom.ifs25033springbootkepanitiaan.framework.auth.AuthSession;
import org.delcom.ifs25033springbootkepanitiaan.usecase.AcaraUseCase;
import org.delcom.ifs25033springbootkepanitiaan.usecase.RundownAiUseCase;
import org.delcom.ifs25033springbootkepanitiaan.usecase.RundownUseCase;
import org.delcom.ifs25033springbootkepanitiaan.usecase.SeksiUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.LocalTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Halaman pengelolaan seksi, rundown, dan persiapan untuk satu acara.
 */
@Route(value = "acara", layout = MainLayout.class)
@PageTitle("Detail Acara")
public class AcaraDetailView extends VerticalLayout implements HasUrlParameter<Integer> {
    private static final Logger LOGGER = LoggerFactory.getLogger(AcaraDetailView.class);

    private final AcaraUseCase acaraUseCase;
    private final SeksiUseCase seksiUseCase;
    private final RundownUseCase rundownUseCase;
    private final RundownAiUseCase rundownAiUseCase;
    private final AcaraPresenter presenter = new AcaraPresenter();
    private final VerticalLayout page = new VerticalLayout();
    private final Span progressText = new Span();
    private final ProgressBar progressBar = new ProgressBar();

    private Acara acara;
    private Integer acaraId;
    private Tab seksiTab;
    private Tab rundownTab;
    private Tab persiapanTab;
    private Tabs detailTabs;
    private VerticalLayout tabContent;
    private boolean aiBusy;

    private record ItemFormFields(
            TextField title,
            TextArea description,
            Select<Integer> section,
            TimePicker start,
            TimePicker end
    ) {
    }

    private record ItemDialogForm(
            ItemFormFields fields,
            Dialog dialog,
            ProgressBar loading,
            Button save,
            Button cancel
    ) {
    }

    public AcaraDetailView(
            AcaraUseCase acaraUseCase,
            SeksiUseCase seksiUseCase,
            RundownUseCase rundownUseCase,
            RundownAiUseCase rundownAiUseCase
    ) {
        this.acaraUseCase = acaraUseCase;
        this.seksiUseCase = seksiUseCase;
        this.rundownUseCase = rundownUseCase;
        this.rundownAiUseCase = rundownAiUseCase;
        setSizeFull();
        setPadding(false);
        setSpacing(false);
        page.setWidthFull();
        page.setPadding(true);
        page.setSpacing(true);
        add(page);
    }

    @Override
    public void setParameter(BeforeEvent event, Integer parameter) {
        page.removeAll();
        User user = AuthSession.currentUser().orElse(null);
        if (user == null) {
            event.forwardTo(LoginView.class);
            return;
        }
        if (parameter == null) {
            showError("Acara tidak ditemukan.");
            event.forwardTo(AcaraView.class);
            return;
        }
        try {
            acara = acaraUseCase.getAcaraForUser(user.getId(), parameter);
            acaraId = parameter;
            buildPage();
        } catch (EntityNotFoundException | ValidationException exception) {
            showError(exception.getMessage());
            event.forwardTo(AcaraView.class);
        }
    }

    private void buildPage() {
        Button backButton = new Button("Kembali", VaadinIcon.ARROW_LEFT.create(),
                event -> UI.getCurrent().navigate(AcaraView.class));
        backButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

        H1 title = new H1(acara.getNama());
        title.getStyle().set("margin", "0");
        Button aiButton = new Button("Buat dengan AI", VaadinIcon.MAGIC.create(),
                event -> runSafely("membuka dialog AI", this::openAiDialog));
        aiButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        HorizontalLayout titleRow = new HorizontalLayout(title, aiButton);
        titleRow.setWidthFull();
        titleRow.setAlignItems(Alignment.CENTER);
        titleRow.setJustifyContentMode(JustifyContentMode.BETWEEN);

        Span date = new Span(presenter.formatTanggal(acara.getTanggal()));
        Span location = new Span(acara.getLokasi() == null || acara.getLokasi().isBlank()
                ? "Lokasi belum diisi" : acara.getLokasi());
        HorizontalLayout information = new HorizontalLayout(date, location);
        information.setSpacing(true);

        Paragraph description = new Paragraph(
                acara.getDeskripsi() == null || acara.getDeskripsi().isBlank()
                        ? "Belum ada deskripsi acara." : acara.getDeskripsi()
        );
        description.getStyle().set("margin", "0");

        HorizontalLayout eventSummary = new HorizontalLayout();
        eventSummary.setWidthFull();
        eventSummary.setAlignItems(Alignment.CENTER);
        eventSummary.setJustifyContentMode(JustifyContentMode.BETWEEN);
        VerticalLayout eventText = new VerticalLayout(titleRow, information, description);
        eventText.setPadding(false);
        eventText.setSpacing(true);
        eventSummary.add(eventText);
        if (acara.getCoverPath() != null && !acara.getCoverPath().isBlank()) {
            Image cover = ImagePreviewDialog.clickableThumbnail(
                    "/uploads/" + acara.getCoverPath(), "Cover " + acara.getNama(), "120px"
            );
            cover.getStyle().set("max-width", "180px");
            eventSummary.add(cover);
        }

        progressText.getStyle().set("font-weight", "600");
        progressBar.setWidthFull();
        progressBar.setMin(0);
        progressBar.setMax(1);
        VerticalLayout progress = new VerticalLayout(progressText, progressBar);
        progress.setPadding(false);
        progress.setSpacing(false);

        seksiTab = new Tab("Seksi");
        rundownTab = new Tab("Rundown");
        persiapanTab = new Tab("Persiapan");
        detailTabs = new Tabs(seksiTab, rundownTab, persiapanTab);
        tabContent = new VerticalLayout();
        tabContent.setWidthFull();
        tabContent.setPadding(false);
        tabContent.setSpacing(true);
        detailTabs.addSelectedChangeListener(event -> showSelectedTab(event.getSelectedTab()));

        page.add(backButton, eventSummary, progress, detailTabs, tabContent);
        refreshProgress();
        showSectionTab();
    }

    private void showSelectedTab(Tab selectedTab) {
        if (selectedTab == seksiTab) {
            showSectionTab();
        } else if (selectedTab == rundownTab) {
            showItemsTab(KategoriItem.RUNDOWN);
        } else if (selectedTab == persiapanTab) {
            showItemsTab(KategoriItem.PERSIAPAN);
        }
    }

    private void showSectionTab() {
        tabContent.removeAll();
        User user = requireUser();
        List<Seksi> sections;
        try {
            sections = seksiUseCase.listSeksi(user.getId(), acaraId);
        } catch (DomainException exception) {
            showError(exception.getMessage());
            return;
        }

        Button addButton = new Button("Tambah Seksi", VaadinIcon.PLUS.create());
        addButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        addButton.addClickListener(event ->
                runSafely("membuka dialog tambah seksi", () -> openSectionDialog(null))
        );

        Grid<Seksi> grid = new Grid<>(Seksi.class, false);
        grid.addColumn(Seksi::getNama).setHeader("Nama").setFlexGrow(1);
        grid.addColumn(Seksi::getKetua).setHeader("Ketua").setAutoWidth(true);
        grid.addColumn(section -> truncate(section.getDeskripsi()))
                .setHeader("Deskripsi").setFlexGrow(1);
        grid.addComponentColumn(section -> buildSectionActions(section))
                .setHeader("Aksi").setAutoWidth(true).setFlexGrow(0);
        grid.setItems(sections);
        grid.setEmptyStateText("- Belum ada seksi!");
        grid.setWidthFull();
        grid.setMinHeight("220px");
        GridStyles.apply(grid);

        tabContent.add(addButton, grid);
    }

    private Component buildSectionActions(Seksi section) {
        Button edit = new Button("Ubah", VaadinIcon.EDIT.create(),
                event -> runSafely("membuka dialog ubah seksi", () -> openSectionDialog(section)));
        edit.getElement().setAttribute("title", "Ubah seksi");
        Button delete = new Button("Hapus", VaadinIcon.TRASH.create(),
                event -> runSafely("membuka konfirmasi hapus seksi", () -> confirmDeleteSection(section)));
        delete.addThemeVariants(ButtonVariant.LUMO_ERROR);
        delete.getElement().setAttribute("title", "Hapus seksi");
        HorizontalLayout actions = new HorizontalLayout(edit, delete);
        actions.setSpacing(true);
        return actions;
    }

    private void openSectionDialog(Seksi section) {
        boolean editing = section != null;
        TextField name = new TextField("Nama");
        name.setWidthFull();
        name.setValue(editing ? section.getNama() : "");
        TextField leader = new TextField("Ketua");
        leader.setWidthFull();
        leader.setValue(editing ? section.getKetua() : "");
        TextArea description = new TextArea("Deskripsi");
        description.setWidthFull();
        description.setMinHeight("110px");
        description.setValue(editing ? section.getDeskripsi() : "");

        Dialog dialog = new Dialog();
        ProgressBar loading = createLoadingBar();
        Button save = new Button("Simpan", VaadinIcon.CHECK.create());
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Button cancel = new Button("Batal", VaadinIcon.CLOSE.create(), event -> dialog.close());
        save.addClickListener(event -> {
            setBusy(true, loading, save, cancel);
            try {
                User user = requireUser();
                if (editing) {
                    seksiUseCase.updateSeksiForUser(
                            user.getId(), section.getId(), name.getValue(), leader.getValue(), description.getValue()
                    );
                } else {
                    seksiUseCase.addSeksi(
                            user.getId(), acaraId, name.getValue(), leader.getValue(), description.getValue()
                    );
                }
                showSectionTab();
                showSuccess(editing ? "Seksi berhasil diperbarui." : "Seksi berhasil ditambahkan.");
                dialog.close();
            } catch (DomainException exception) {
                setBusy(false, loading, save, cancel);
                showError(exception.getMessage());
            } catch (RuntimeException exception) {
                setBusy(false, loading, save, cancel);
                showUnexpectedError("menyimpan seksi", exception);
            }
        });

        VerticalLayout body = new VerticalLayout(name, leader, description, loading);
        body.setPadding(false);
        body.setSpacing(true);
        configureDialog(dialog, editing ? "Ubah Seksi" : "Tambah Seksi", body, cancel, save);
        dialog.open();
    }

    private void confirmDeleteSection(Seksi section) {
        Dialog dialog = new Dialog();
        Paragraph warning = new Paragraph(
                "Seksi \"" + section.getNama()
                        + "\" akan dihapus. Item rundown yang terhubung TIDAK ikut terhapus, "
                        + "tetapi tidak lagi terhubung ke seksi ini."
        );
        Button confirm = new Button("Hapus Seksi", VaadinIcon.TRASH.create());
        confirm.addThemeVariants(ButtonVariant.LUMO_ERROR);
        Button cancel = new Button("Batal", VaadinIcon.CLOSE.create(), event -> dialog.close());
        ProgressBar loading = createLoadingBar();
        confirm.addClickListener(event -> {
            setBusy(true, loading, confirm, cancel);
            try {
                seksiUseCase.removeSeksiForUser(requireUser().getId(), section.getId());
                showSectionTab();
                showSuccess("Seksi berhasil dihapus.");
                dialog.close();
            } catch (DomainException exception) {
                setBusy(false, loading, confirm, cancel);
                showError(exception.getMessage());
            } catch (RuntimeException exception) {
                setBusy(false, loading, confirm, cancel);
                showUnexpectedError("menghapus seksi", exception);
            }
        });
        configureDialog(dialog, "Konfirmasi Hapus Seksi",
                new VerticalLayout(warning, loading), cancel, confirm);
        dialog.open();
    }

    private void showItemsTab(KategoriItem category) {
        tabContent.removeAll();
        User user = requireUser();
        List<Seksi> sections;
        try {
            sections = seksiUseCase.listSeksi(user.getId(), acaraId);
        } catch (DomainException exception) {
            showError(exception.getMessage());
            return;
        }

        TextField search = new TextField();
        search.setPlaceholder("Cari judul");
        search.setClearButtonVisible(true);
        search.setValueChangeMode(ValueChangeMode.LAZY);

        Select<RundownStatusFilter> status = new Select<>();
        status.setLabel("Status");
        status.setItems(RundownStatusFilter.values());
        status.setItemLabelGenerator(this::statusLabel);
        status.setValue(RundownStatusFilter.ALL);
        status.setWidth("180px");

        Button addButton = new Button("Tambah Item", VaadinIcon.PLUS.create());
        addButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        HorizontalLayout toolbar = new HorizontalLayout(search, status, addButton);
        toolbar.setWidthFull();
        toolbar.setAlignItems(Alignment.END);
        search.setWidth("min(420px, 100%)");

        Grid<RundownItem> grid = new Grid<>(RundownItem.class, false);
        grid.addComponentColumn(item -> buildDoneCheckbox(item, category, search, status, grid))
                .setHeader("Selesai").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(this::formatTimeRange).setHeader("Waktu").setAutoWidth(true);
        grid.addColumn(RundownItem::getJudul).setHeader("Judul").setFlexGrow(1);
        grid.addColumn(item -> findSectionName(item, sections)).setHeader("Seksi").setAutoWidth(true);
        grid.addColumn(this::formatDuration).setHeader("Durasi").setAutoWidth(true);
        grid.addComponentColumn(item -> buildItemActions(item, category, search, status, sections, grid))
                .setHeader("Aksi").setAutoWidth(true).setFlexGrow(0);
        grid.setEmptyStateText(category == KategoriItem.RUNDOWN
                ? "- Belum ada item rundown!" : "- Belum ada item persiapan!");
        grid.setWidthFull();
        grid.setMinHeight("260px");
        GridStyles.apply(grid);

        Runnable reload = () -> loadItems(category, search, status, grid);
        search.addValueChangeListener(event -> reload.run());
        status.addValueChangeListener(event -> {
            if (event.isFromClient()) {
                reload.run();
            }
        });
        addButton.addClickListener(event -> runSafely(
                "membuka dialog tambah item",
                () -> openItemDialog(null, category, sections, reload)
        ));
        tabContent.add(toolbar, grid);
        reload.run();
    }

    private Component buildDoneCheckbox(
            RundownItem item,
            KategoriItem category,
            TextField search,
            Select<RundownStatusFilter> status,
            Grid<RundownItem> grid
    ) {
        Checkbox done = new Checkbox();
        done.setValue(item.isSelesai());
        done.getElement().setAttribute("aria-label", "Tandai " + item.getJudul() + " selesai");
        done.addValueChangeListener(event -> {
            if (!event.isFromClient()) {
                return;
            }
            try {
                rundownUseCase.setSelesai(requireUser().getId(), item.getId(), event.getValue());
                refreshProgress();
                showSuccess(event.getValue() ? "Item ditandai selesai." : "Item ditandai belum selesai.");
            } catch (DomainException exception) {
                showError(exception.getMessage());
            } catch (RuntimeException exception) {
                showUnexpectedError("mengubah status item", exception);
            }
            runSafely("memuat ulang item", () -> loadItems(category, search, status, grid));
        });
        return done;
    }

    private Component buildItemActions(
            RundownItem item,
            KategoriItem category,
            TextField search,
            Select<RundownStatusFilter> status,
            List<Seksi> sections,
            Grid<RundownItem> grid
    ) {
        Runnable reload = () -> loadItems(category, search, status, grid);
        Button edit = new Button("Ubah", VaadinIcon.EDIT.create(),
                event -> runSafely(
                        "membuka dialog ubah item",
                        () -> openItemDialog(item, category, sections, reload)
                ));
        edit.getElement().setAttribute("title", "Ubah item");
        Button delete = new Button("Hapus", VaadinIcon.TRASH.create(),
                event -> runSafely("membuka konfirmasi hapus item",
                        () -> confirmDeleteItem(item, reload)));
        delete.addThemeVariants(ButtonVariant.LUMO_ERROR);
        delete.getElement().setAttribute("title", "Hapus item");
        HorizontalLayout actions = new HorizontalLayout(edit, delete);
        actions.setSpacing(true);
        return actions;
    }

    private void loadItems(
            KategoriItem category,
            TextField search,
            Select<RundownStatusFilter> status,
            Grid<RundownItem> grid
    ) {
        try {
            List<RundownItem> items = rundownUseCase.listItems(
                    requireUser().getId(),
                    acaraId,
                    category,
                    status.getValue(),
                    search.getValue()
            );
            grid.setItems(items);
        } catch (DomainException exception) {
            showError(exception.getMessage());
        } catch (RuntimeException exception) {
            showUnexpectedError("memuat item", exception);
        }
    }

    private void openItemDialog(
            RundownItem item,
            KategoriItem category,
            List<Seksi> sections,
            Runnable reload
    ) {
        boolean editing = item != null;
        TextField title = new TextField("Judul");
        title.setWidthFull();
        title.setValue(editing ? item.getJudul() : "");
        TextArea description = new TextArea("Deskripsi");
        description.setWidthFull();
        description.setMinHeight("100px");
        description.setValue(editing ? item.getDeskripsi() : "");

        Select<Integer> section = new Select<>();
        section.setLabel("Seksi (opsional)");
        section.setItems(sections.stream().map(Seksi::getId).toList());
        section.setItemLabelGenerator(id -> {
            if (id == null) {
                return "- Tanpa seksi -";
            }
            return sections.stream()
                    .filter(candidate -> candidate.getId() == id)
                    .map(Seksi::getNama)
                    .findFirst()
                    .orElse("- Tanpa seksi -");
        });
        section.setEmptySelectionAllowed(true);
        section.setEmptySelectionCaption("- Tanpa seksi -");
        section.setValue(editing ? item.getSeksiId() : null);
        section.setWidthFull();

        TimePicker start = new TimePicker("Waktu Mulai (opsional)");
        TimePicker end = new TimePicker("Waktu Selesai (opsional)");
        start.setWidthFull();
        end.setWidthFull();
        start.setValue(editing ? item.getWaktuMulai() : null);
        end.setValue(editing ? item.getWaktuSelesai() : null);
        HorizontalLayout times = new HorizontalLayout(start, end);
        times.setWidthFull();

        Dialog dialog = new Dialog();
        ProgressBar loading = createLoadingBar();
        Button save = new Button("Simpan", VaadinIcon.CHECK.create());
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Button cancel = new Button("Batal", VaadinIcon.CLOSE.create(), event -> dialog.close());
        ItemFormFields fields = new ItemFormFields(title, description, section, start, end);
        ItemDialogForm form = new ItemDialogForm(
                fields, dialog, loading, save, cancel
        );
        save.addClickListener(event -> saveItem(item, category, form, reload));

        VerticalLayout body = new VerticalLayout(title, description, section, times, loading);
        body.setPadding(false);
        body.setSpacing(true);
        configureDialog(dialog, editing ? "Ubah Item" : "Tambah Item", body, cancel, save);
        dialog.open();
    }

    private void saveItem(
            RundownItem item,
            KategoriItem category,
            ItemDialogForm form,
            Runnable reload
    ) {
        setBusy(true, form.loading(), form.save(), form.cancel());
        try {
            persistItem(requireUser().getId(), item, category, form);
            reload.run();
            refreshProgress();
            showSuccess(item == null ? "Item berhasil ditambahkan." : "Item berhasil diperbarui.");
            form.dialog().close();
        } catch (DomainException exception) {
            setBusy(false, form.loading(), form.save(), form.cancel());
            showError(exception.getMessage());
        } catch (RuntimeException exception) {
            setBusy(false, form.loading(), form.save(), form.cancel());
            showUnexpectedError(
                    item == null ? "menyimpan item" : "mengubah item",
                    exception
            );
        }
    }

    private void persistItem(int userId, RundownItem item, KategoriItem category, ItemDialogForm form)
            throws DomainException {
        if (item != null) {
            boolean clearTime = form.fields().start().getValue() == null
                    && form.fields().end().getValue() == null;
            rundownUseCase.updateItemForUser(
                    userId,
                    item.getId(),
                    form.fields().section().getValue(),
                    form.fields().section().getValue() == null,
                    form.fields().title().getValue(),
                    form.fields().description().getValue(),
                    form.fields().start().getValue(),
                    form.fields().end().getValue(),
                    clearTime
            );
        } else {
            rundownUseCase.addItem(
                    userId,
                    acaraId,
                    form.fields().section().getValue(),
                    category,
                    form.fields().title().getValue(),
                    form.fields().description().getValue(),
                    form.fields().start().getValue(),
                    form.fields().end().getValue()
            );
        }
    }

    private void confirmDeleteItem(RundownItem item, Runnable reload) {
        Dialog dialog = new Dialog();
        Paragraph warning = new Paragraph("Yakin ingin menghapus item \"" + item.getJudul() + "\"?");
        ProgressBar loading = createLoadingBar();
        Button confirm = new Button("Hapus Item", VaadinIcon.TRASH.create());
        confirm.addThemeVariants(ButtonVariant.LUMO_ERROR);
        Button cancel = new Button("Batal", VaadinIcon.CLOSE.create(), event -> dialog.close());
        confirm.addClickListener(event -> {
            setBusy(true, loading, confirm, cancel);
            try {
                rundownUseCase.removeItemForUser(requireUser().getId(), item.getId());
                reload.run();
                refreshProgress();
                showSuccess("Item berhasil dihapus.");
                dialog.close();
            } catch (DomainException exception) {
                setBusy(false, loading, confirm, cancel);
                showError(exception.getMessage());
            } catch (RuntimeException exception) {
                setBusy(false, loading, confirm, cancel);
                showUnexpectedError("menghapus item", exception);
            }
        });
        configureDialog(dialog, "Konfirmasi Hapus Item",
                new VerticalLayout(warning, loading), cancel, confirm);
        dialog.open();
    }

    private void openAiDialog() {
        Paragraph hint = new Paragraph(
                "Jelaskan susunan acara yang dibutuhkan. AI akan membuat rancangan rundown dan persiapan."
        );
        TextArea instruction = new TextArea("Instruksi");
        instruction.setPlaceholder("Susun rundown dan persiapan seminar nasional satu hari, 150 peserta, mulai 08.00");
        instruction.setMaxLength(1000);
        instruction.setWidthFull();
        instruction.setMinHeight("120px");

        Span privacyWarning = new Span("Jangan menuliskan data pribadi; teks dikirim ke layanan AI.");
        privacyWarning.getStyle()
                .set("font-size", "0.85rem")
                .set("color", "#92400E");
        Span selectedCount = new Span("0 item terpilih");
        selectedCount.getStyle().set("font-weight", "600");

        Grid<AiGeneratedItem> previewGrid = new Grid<>(AiGeneratedItem.class, false);
        previewGrid.setSelectionMode(Grid.SelectionMode.MULTI);
        previewGrid.addColumn(item -> item.kategori().label()).setHeader("Kategori").setAutoWidth(true);
        previewGrid.addColumn(AiGeneratedItem::judul).setHeader("Judul").setFlexGrow(1);
        previewGrid.addColumn(this::formatTimeRange).setHeader("Waktu").setAutoWidth(true);
        previewGrid.addColumn(item -> truncate(item.deskripsi())).setHeader("Deskripsi").setFlexGrow(1);
        previewGrid.setWidthFull();
        previewGrid.setHeight("320px");
        previewGrid.setEmptyStateText("Belum ada hasil pratinjau.");
        previewGrid.setVisible(false);

        ProgressBar loading = createLoadingBar();
        Button processButton = new Button("Proses AI", VaadinIcon.MAGIC.create());
        processButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Button applyButton = new Button("Terapkan (0)", VaadinIcon.CHECK.create());
        applyButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        applyButton.setEnabled(false);
        Dialog dialog = new Dialog();
        Button cancelButton = new Button("Tutup", VaadinIcon.CLOSE.create(), event -> dialog.close());

        previewGrid.addSelectionListener(event ->
                updateAiSelectionCount(previewGrid, selectedCount, applyButton)
        );
        processButton.addClickListener(event -> runSafely(
                "memulai proses AI",
                () -> startAiGeneration(
                        dialog, instruction, loading, processButton, applyButton,
                        previewGrid, selectedCount
                )
        ));
        applyButton.addClickListener(event -> runSafely(
                "menerapkan item AI",
                () -> applyAiSelection(dialog, instruction, loading, processButton, applyButton, previewGrid)
        ));

        VerticalLayout body = new VerticalLayout(
                hint, instruction, privacyWarning, loading, selectedCount, previewGrid
        );
        body.setPadding(false);
        body.setSpacing(true);
        configureDialog(dialog, "Buat Rundown dengan AI", body, cancelButton, processButton, applyButton);
        dialog.setWidth("min(720px, 95vw)");
        dialog.open();
    }

    private void startAiGeneration(
            Dialog dialog,
            TextArea instruction,
            ProgressBar loading,
            Button processButton,
            Button applyButton,
            Grid<AiGeneratedItem> previewGrid,
            Span selectedCount
    ) {
        int userId = requireUser().getId();
        int targetAcaraId = acaraId;
        UI ui = UI.getCurrent();
        String prompt = instruction.getValue();

        previewGrid.deselectAll();
        previewGrid.setItems(List.of());
        previewGrid.setVisible(false);
        updateAiSelectionCount(previewGrid, selectedCount, applyButton);
        setAiBusy(true, instruction, loading, processButton, applyButton, previewGrid);
        ui.setPollInterval(400);

        try {
            CompletableFuture.supplyAsync(() -> {
                try {
                    return new AiGenerationResult(
                            rundownAiUseCase.generate(userId, targetAcaraId, prompt), null, null
                    );
                } catch (DomainException exception) {
                    return new AiGenerationResult(null, exception, null);
                } catch (RuntimeException exception) {
                    return new AiGenerationResult(null, null, exception);
                }
            }).thenAccept(result -> deliverAiResult(
                    ui, dialog, result, instruction, loading, processButton, applyButton,
                    previewGrid, selectedCount
            ));
        } catch (RuntimeException exception) {
            ui.setPollInterval(-1);
            setAiBusy(false, instruction, loading, processButton, applyButton, previewGrid);
            showUnexpectedError("menjadwalkan pembuatan item AI", exception);
        }
    }

    private void deliverAiResult(
            UI ui,
            Dialog dialog,
            AiGenerationResult result,
            TextArea instruction,
            ProgressBar loading,
            Button processButton,
            Button applyButton,
            Grid<AiGeneratedItem> previewGrid,
            Span selectedCount
    ) {
        try {
            ui.access(() -> {
                try {
                    if (dialog.isOpened()) {
                        if (result.domainError() != null) {
                            showError(result.domainError().getMessage());
                        } else if (result.runtimeError() != null) {
                            showUnexpectedError("memproses hasil AI", result.runtimeError());
                        } else {
                            List<AiGeneratedItem> items = result.items();
                            previewGrid.setItems(items);
                            previewGrid.asMultiSelect().setValue(new LinkedHashSet<>(items));
                            previewGrid.setVisible(true);
                            updateAiSelectionCount(previewGrid, selectedCount, applyButton);
                        }
                    }
                } catch (RuntimeException exception) {
                    showUnexpectedError("menampilkan pratinjau AI", exception);
                } finally {
                    ui.setPollInterval(-1);
                    setAiBusy(false, instruction, loading, processButton, applyButton, previewGrid);
                }
            });
        } catch (UIDetachedException exception) {
            LOGGER.debug("UI dilepas sebelum hasil AI dapat ditampilkan.");
        }
    }

    private void applyAiSelection(
            Dialog dialog,
            TextArea instruction,
            ProgressBar loading,
            Button processButton,
            Button applyButton,
            Grid<AiGeneratedItem> previewGrid
    ) {
        List<AiGeneratedItem> selectedItems = List.copyOf(previewGrid.getSelectedItems());
        if (selectedItems.isEmpty()) {
            return;
        }
        int userId = requireUser().getId();
        int targetAcaraId = acaraId;
        setAiBusy(true, instruction, loading, processButton, applyButton, previewGrid);
        try {
            List<RundownItem> savedItems = rundownAiUseCase.saveGenerated(
                    userId, targetAcaraId, selectedItems
            );
            reloadSelectedTab();
            refreshProgress();
            showSuccess(savedItems.size() + " item ditambahkan");
            setAiBusy(false, instruction, loading, processButton, applyButton, previewGrid);
            dialog.close();
        } catch (DomainException exception) {
            setAiBusy(false, instruction, loading, processButton, applyButton, previewGrid);
            showError(exception.getMessage());
        } catch (RuntimeException exception) {
            setAiBusy(false, instruction, loading, processButton, applyButton, previewGrid);
            showUnexpectedError("menerapkan item AI", exception);
        }
    }

    private void reloadSelectedTab() {
        if (detailTabs != null) {
            showSelectedTab(detailTabs.getSelectedTab());
        }
    }

    private void updateAiSelectionCount(
            Grid<AiGeneratedItem> previewGrid,
            Span selectedCount,
            Button applyButton
    ) {
        int count = previewGrid.getSelectedItems().size();
        selectedCount.setText(count + " item terpilih");
        applyButton.setText("Terapkan (" + count + ")");
        applyButton.setEnabled(count > 0 && !aiBusy);
    }

    private void setAiBusy(
            boolean busy,
            TextArea instruction,
            ProgressBar loading,
            Button processButton,
            Button applyButton,
            Grid<AiGeneratedItem> previewGrid
    ) {
        aiBusy = busy;
        loading.setVisible(busy);
        instruction.setEnabled(!busy);
        processButton.setEnabled(!busy);
        previewGrid.setEnabled(!busy);
        applyButton.setEnabled(!busy && !previewGrid.getSelectedItems().isEmpty());
    }

    private String formatTimeRange(AiGeneratedItem item) {
        LocalTime start = item.waktuMulai();
        LocalTime end = item.waktuSelesai();
        if (start == null && end == null) {
            return "-";
        }
        return (start == null ? "-" : start.toString())
                + " - "
                + (end == null ? "-" : end.toString());
    }

    private void refreshProgress() {
        try {
            List<RundownItem> items = rundownUseCase.listItems(
                    requireUser().getId(),
                    acaraId,
                    null,
                    RundownStatusFilter.ALL,
                    ""
            );
            long completed = items.stream().filter(RundownItem::isSelesai).count();
            progressText.setText(completed + " dari " + items.size() + " item selesai");
            progressBar.setValue(items.isEmpty() ? 0 : (double) completed / items.size());
        } catch (DomainException exception) {
            progressText.setText("Progres tidak dapat dimuat.");
            progressBar.setValue(0);
            showError(exception.getMessage());
        } catch (RuntimeException exception) {
            progressText.setText("Progres tidak dapat dimuat.");
            progressBar.setValue(0);
            showUnexpectedError("memuat progres acara", exception);
        }
    }

    private String formatTimeRange(RundownItem item) {
        LocalTime start = item.getWaktuMulai();
        LocalTime end = item.getWaktuSelesai();
        if (start == null && end == null) {
            return "-";
        }
        return (start == null ? "-" : start.toString())
                + " - "
                + (end == null ? "-" : end.toString());
    }

    private String formatDuration(RundownItem item) {
        Optional<Duration> duration = item.durasi();
        if (duration.isEmpty()) {
            return "-";
        }
        long minutes = duration.get().toMinutes();
        long hours = minutes / 60;
        long remainingMinutes = minutes % 60;
        if (hours == 0) {
            return minutes + " menit";
        }
        if (remainingMinutes == 0) {
            return hours + " jam";
        }
        return hours + " jam " + remainingMinutes + " menit";
    }

    private String findSectionName(RundownItem item, List<Seksi> sections) {
        if (item.getSeksiId() == null) {
            return "-";
        }
        return sections.stream()
                .filter(section -> section.getId() == item.getSeksiId())
                .map(Seksi::getNama)
                .findFirst()
                .orElse("-");
    }

    private String statusLabel(RundownStatusFilter filter) {
        return switch (filter) {
            case ALL -> "Semua";
            case UNFINISHED -> "Belum Selesai";
            case FINISHED -> "Selesai";
        };
    }

    private String truncate(String value) {
        if (value == null || value.isBlank()) {
            return "-";
        }
        return value.length() > 80 ? value.substring(0, 77) + "..." : value;
    }

    private User requireUser() {
        return AuthSession.currentUser().orElseThrow();
    }

    private ProgressBar createLoadingBar() {
        ProgressBar loading = new ProgressBar();
        loading.setIndeterminate(true);
        loading.setVisible(false);
        loading.setWidthFull();
        return loading;
    }

    private void setBusy(boolean busy, ProgressBar loading, Button... buttons) {
        loading.setVisible(busy);
        for (Button button : buttons) {
            button.setEnabled(!busy);
        }
    }

    private void configureDialog(Dialog dialog, String title, Component body, Button... footerButtons) {
        dialog.setHeaderTitle(title);
        dialog.setWidth("min(640px, 95vw)");
        dialog.setCloseOnEsc(false);
        dialog.setCloseOnOutsideClick(false);
        HorizontalLayout actions = new HorizontalLayout(footerButtons);
        actions.setWidthFull();
        actions.setJustifyContentMode(JustifyContentMode.END);
        dialog.add(body, actions);
    }

    private void showError(String message) {
        Notification notification = Notification.show(
                message == null || message.isBlank() ? "Terjadi kesalahan." : message,
                5000,
                Notification.Position.BOTTOM_START
        );
        notification.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }

    private void showSuccess(String message) {
        Notification notification = Notification.show(
                message, 3000, Notification.Position.BOTTOM_START
        );
        notification.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }

    private void runSafely(String action, Runnable operation) {
        try {
            operation.run();
        } catch (RuntimeException exception) {
            showUnexpectedError(action, exception);
        }
    }

    private void showUnexpectedError(String action, RuntimeException exception) {
        LOGGER.error("Kesalahan tak terduga saat {} ({}).", action, exception.getClass().getSimpleName());
        showError("Terjadi kesalahan, coba lagi");
    }

    private record AiGenerationResult(
            List<AiGeneratedItem> items,
            DomainException domainError,
            RuntimeException runtimeError
    ) {
    }
}

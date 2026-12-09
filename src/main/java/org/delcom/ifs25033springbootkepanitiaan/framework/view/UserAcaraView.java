package org.delcom.ifs25033springbootkepanitiaan.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25033springbootkepanitiaan.adapter.presenter.AcaraPresenter;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Acara;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.RingkasanAcara;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.RundownItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Seksi;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.User;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.EntityNotFoundException;
import org.delcom.ifs25033springbootkepanitiaan.framework.auth.AuthSession;
import org.delcom.ifs25033springbootkepanitiaan.usecase.AcaraUseCase;
import org.delcom.ifs25033springbootkepanitiaan.usecase.RundownUseCase;
import org.delcom.ifs25033springbootkepanitiaan.usecase.SeksiUseCase;
import org.delcom.ifs25033springbootkepanitiaan.usecase.UserUseCase;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Halaman baca-saja untuk melihat acara milik pengguna lain oleh admin.
 */
@Route(value = "user-acara", layout = MainLayout.class)
@PageTitle("Acara Pengguna")
public class UserAcaraView extends VerticalLayout implements HasUrlParameter<Integer>, BeforeEnterObserver {
    private final UserUseCase userUseCase;
    private final AcaraUseCase acaraUseCase;
    private final SeksiUseCase seksiUseCase;
    private final RundownUseCase rundownUseCase;
    private final Clock clock;
    private final AcaraPresenter presenter = new AcaraPresenter();
    private final VerticalLayout content = new VerticalLayout();
    private final Grid<Acara> acaraGrid = new Grid<>(Acara.class, false);

    public UserAcaraView(
            UserUseCase userUseCase,
            AcaraUseCase acaraUseCase,
            SeksiUseCase seksiUseCase,
            RundownUseCase rundownUseCase,
            Clock clock
    ) {
        this.userUseCase = userUseCase;
        this.acaraUseCase = acaraUseCase;
        this.seksiUseCase = seksiUseCase;
        this.rundownUseCase = rundownUseCase;
        this.clock = clock;

        setSizeFull();
        setPadding(true);
        setSpacing(false);
        getStyle().set("background", "#F3F4F6");
        content.setWidthFull();
        content.setPadding(false);
        content.setSpacing(true);
        add(content);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        User current = AuthSession.currentUser().orElse(null);
        if (current == null) {
            event.forwardTo(LoginView.class);
        } else if (!current.isAdmin()) {
            event.forwardTo(AcaraView.class);
        }
    }

    @Override
    public void setParameter(BeforeEvent event, Integer userId) {
        content.removeAll();
        User current = AuthSession.currentUser().orElse(null);
        if (current == null) {
            event.forwardTo(LoginView.class);
            return;
        }
        if (!current.isAdmin()) {
            event.forwardTo(AcaraView.class);
            return;
        }
        if (userId == null) {
            showNotFound();
            event.forwardTo(UsersView.class);
            return;
        }
        try {
            User owner = userUseCase.getUser(userId);
            showAcara(owner);
        } catch (EntityNotFoundException exception) {
            showNotFound();
            event.forwardTo(UsersView.class);
        }
    }

    private void showAcara(User owner) {
        Button back = new Button("Kembali", VaadinIcon.ARROW_LEFT.create(),
                event -> UI.getCurrent().navigate(UsersView.class));
        back.getStyle().set("cursor", "pointer");

        H1 title = new H1("Acara milik " + owner.getFullName());
        title.getStyle().set("margin", "0");
        Span readOnly = new Span("Mode hanya-baca");
        readOnly.getElement().getThemeList().add("badge");
        HorizontalLayout heading = new HorizontalLayout(title, readOnly);
        heading.setWidthFull();
        heading.setAlignItems(Alignment.CENTER);
        heading.setJustifyContentMode(JustifyContentMode.BETWEEN);

        RingkasanAcara summary = acaraUseCase.ringkasan(
                owner.getId(), LocalDate.now(clock)
        );
        HorizontalLayout summaryCards = buildSummaryCards(summary);
        configureGrid();
        acaraGrid.setItems(acaraUseCase.listAcara(owner.getId(), null, null));

        Div card = PageCard.wrap(back, heading, summaryCards, acaraGrid);
        content.add(card);
        content.expand(card);
        card.getStyle().set("min-height", "0");
    }

    private HorizontalLayout buildSummaryCards(RingkasanAcara summary) {
        HorizontalLayout cards = new HorizontalLayout(
                createSummaryCard("Total Acara", summary.totalAcara(), "#DBEAFE", "#1D4ED8"),
                createSummaryCard("Total Item Rundown", summary.totalItem(), "#EDE9FE", "#7C3AED"),
                createSummaryCard("Item Belum Selesai", summary.itemBelumSelesai(), "#FEF3C7", "#D97706"),
                createSummaryCard("Acara Mendekati (7 hari)", summary.acaraMendekati(), "#DCFCE7", "#16A34A")
        );
        cards.setWidthFull();
        cards.setSpacing(true);
        cards.getStyle().set("align-items", "stretch");
        return cards;
    }

    private Div createSummaryCard(String label, int value, String background, String accent) {
        Span caption = new Span(label);
        caption.getStyle()
                .set("display", "block")
                .set("font-size", "0.8rem")
                .set("font-weight", "500")
                .set("color", accent);
        Span count = new Span(String.valueOf(value));
        count.getStyle()
                .set("display", "block")
                .set("margin-top", "0.15rem")
                .set("font-size", "1.35rem")
                .set("font-weight", "700")
                .set("line-height", "1.1")
                .set("color", accent);
        Div card = new Div(caption, count);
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
        acaraGrid.removeAllColumns();
        acaraGrid.addComponentColumn(this::coverThumbnail)
                .setHeader("Cover").setAutoWidth(true).setFlexGrow(0);
        acaraGrid.addColumn(Acara::getNama).setHeader("Nama").setFlexGrow(1);
        acaraGrid.addColumn(acara -> presenter.formatTanggal(acara.getTanggal()))
                .setHeader("Tanggal").setAutoWidth(true);
        acaraGrid.addColumn(acara -> acara.getLokasi() == null || acara.getLokasi().isBlank()
                        ? "-" : acara.getLokasi())
                .setHeader("Lokasi").setFlexGrow(1);
        acaraGrid.addColumn(acara -> truncate(acara.getDeskripsi()))
                .setHeader("Deskripsi").setFlexGrow(1);
        acaraGrid.addComponentColumn(acara -> {
            Button viewContents = new Button("Lihat Isi", VaadinIcon.EYE.create(),
                    event -> openContentsDialog(acara));
            viewContents.getElement().setAttribute("title", "Lihat seksi dan item acara");
            return viewContents;
        }).setHeader("Tindakan").setAutoWidth(true);
        acaraGrid.setEmptyStateText("- Pengguna ini belum memiliki acara!");
        acaraGrid.setWidthFull();
        acaraGrid.setMinHeight("300px");
        GridStyles.apply(acaraGrid);
    }

    private Component coverThumbnail(Acara acara) {
        if (acara.getCoverPath() == null || acara.getCoverPath().isBlank()) {
            return new Span("-");
        }
        return ImagePreviewDialog.clickableThumbnail(
                "/uploads/" + acara.getCoverPath(),
                "Cover acara",
                "48px"
        );
    }

    private void openContentsDialog(Acara acara) {
        List<Seksi> sections = seksiUseCase.listSeksiByAcara(acara.getId());
        List<RundownItem> items = rundownUseCase.listItemsByAcara(acara.getId());
        Map<Integer, String> sectionNames = sections.stream()
                .collect(Collectors.toMap(Seksi::getId, Seksi::getNama));

        Grid<Seksi> sectionGrid = new Grid<>(Seksi.class, false);
        sectionGrid.addColumn(Seksi::getNama).setHeader("Nama").setFlexGrow(1);
        sectionGrid.addColumn(section -> section.getKetua().isBlank() ? "-" : section.getKetua())
                .setHeader("Ketua").setFlexGrow(1);
        sectionGrid.setItems(sections);
        sectionGrid.setEmptyStateText("- Belum ada seksi!");
        sectionGrid.setWidthFull();
        GridStyles.apply(sectionGrid);

        Grid<RundownItem> itemGrid = new Grid<>(RundownItem.class, false);
        itemGrid.addColumn(item -> item.getKategori().label())
                .setHeader("Kategori").setAutoWidth(true);
        itemGrid.addColumn(this::formatTimeRange).setHeader("Waktu").setAutoWidth(true);
        itemGrid.addColumn(RundownItem::getJudul).setHeader("Judul").setFlexGrow(1);
        itemGrid.addColumn(item -> item.getSeksiId() == null
                        ? "-" : sectionNames.getOrDefault(item.getSeksiId(), "-"))
                .setHeader("Seksi").setAutoWidth(true);
        itemGrid.addColumn(item -> item.isSelesai() ? "Ya" : "Tidak")
                .setHeader("Selesai").setAutoWidth(true);
        itemGrid.setItems(items);
        itemGrid.setEmptyStateText("- Belum ada item!");
        itemGrid.setWidthFull();
        GridStyles.apply(itemGrid);

        H3 sectionsTitle = new H3("Seksi");
        H3 itemsTitle = new H3("Rundown dan Persiapan");
        VerticalLayout body = new VerticalLayout(sectionsTitle, sectionGrid, itemsTitle, itemGrid);
        body.setPadding(false);
        body.setSpacing(true);

        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Isi acara: " + acara.getNama());
        dialog.setWidth("min(900px, 95vw)");
        dialog.setCloseOnEsc(true);
        dialog.setCloseOnOutsideClick(true);
        Button close = new Button("Tutup", event -> dialog.close());
        HorizontalLayout footer = new HorizontalLayout(close);
        footer.setWidthFull();
        footer.setJustifyContentMode(JustifyContentMode.END);
        dialog.add(body, footer);
        dialog.open();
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

    private String truncate(String value) {
        if (value == null || value.isBlank()) {
            return "-";
        }
        return value.length() > 80 ? value.substring(0, 77) + "..." : value;
    }

    private void showNotFound() {
        Notification notification = Notification.show(
                "Pengguna tidak ditemukan.",
                5000,
                Notification.Position.BOTTOM_START
        );
        notification.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }
}

package org.delcom.ifs25033springbootkepanitiaan.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Role;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.User;
import org.delcom.ifs25033springbootkepanitiaan.framework.auth.AuthSession;
import org.delcom.ifs25033springbootkepanitiaan.usecase.AcaraUseCase;
import org.delcom.ifs25033springbootkepanitiaan.usecase.UserUseCase;

@Route(value = "users", layout = MainLayout.class)
@PageTitle("Daftar Pengguna")
public class UsersView extends VerticalLayout implements BeforeEnterObserver {
    private final UserUseCase userUseCase;
    private final AcaraUseCase acaraUseCase;
    private final Grid<User> grid = new Grid<>(User.class, false);

    public UsersView(UserUseCase userUseCase, AcaraUseCase acaraUseCase) {
        this.userUseCase = userUseCase;
        this.acaraUseCase = acaraUseCase;
        setSizeFull();
        setPadding(true);
        setSpacing(false);
        getStyle().set("background", "#F3F4F6");

        grid.addColumn(User::getFullName).setHeader("Nama Lengkap").setFlexGrow(1);
        grid.addColumn(User::getUsername).setHeader("Username").setFlexGrow(1);
        grid.addColumn(user -> user.getRole() == Role.ADMIN ? "Admin" : "Pengguna")
                .setHeader("Peran").setAutoWidth(true);
        grid.addColumn(user -> acaraUseCase.listAcara(user.getId(), null, null).size())
                .setHeader("Jumlah Acara").setAutoWidth(true);
        grid.addComponentColumn(user -> {
            Button open = new Button("Lihat Acara", event ->
                    UI.getCurrent().navigate(UserAcaraView.class, user.getId()));
            open.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
            open.getStyle().set("cursor", "pointer");
            return open;
        }).setHeader("Tindakan").setAutoWidth(true);
        grid.setEmptyStateText("- Belum ada pengguna!");
        grid.setSizeFull();
        GridStyles.apply(grid);

        H1 title = new H1("Daftar Pengguna");
        title.getStyle().set("margin", "0");
        Paragraph subtitle = new Paragraph("Daftar pengguna dan jumlah acara. Data pengguna hanya dapat dilihat.");
        subtitle.getStyle().set("margin", "0").set("color", "#4B5563");

        Div card = PageCard.wrap(title, subtitle, grid);
        add(card);
        expand(card);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        User current = AuthSession.currentUser().orElse(null);
        if (current == null) {
            event.forwardTo(LoginView.class);
        } else if (!current.isAdmin()) {
            event.forwardTo(AcaraView.class);
        } else {
            grid.setItems(userUseCase.listUsers());
        }
    }
}
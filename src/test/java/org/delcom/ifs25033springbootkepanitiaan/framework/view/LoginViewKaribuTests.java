package org.delcom.ifs25033springbootkepanitiaan.framework.view;

import com.github.mvysny.kaributesting.v10.ButtonKt;
import com.github.mvysny.kaributesting.v10.MockVaadin;
import com.github.mvysny.kaributesting.v10.Routes;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Role;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.User;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.ValidationException;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.IUserRepository;
import org.delcom.ifs25033springbootkepanitiaan.usecase.AuthUseCase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LoginViewKaribuTests {
    private static final String INVALID_CREDENTIALS = "Username atau password salah";

    @AfterEach
    void tearDown() {
        MockVaadin.tearDown();
    }

    @Test
    void invalidPasswordShowsNotification() throws Exception {
        setupRoutes();
        AuthUseCase authUseCase = mock(AuthUseCase.class);
        IUserRepository userRepository = mock(IUserRepository.class);
        doThrow(new ValidationException(INVALID_CREDENTIALS))
                .when(authUseCase).login(anyString(), anyString());

        LoginView view = new LoginView(authUseCase, userRepository);
        UI.getCurrent().add(view);
        Button submit = findById(view, "login-submit", Button.class);
        assertNotNull(submit);

        Notification notification = mock(Notification.class);
        try (MockedStatic<Notification> notifications = mockStatic(Notification.class)) {
            notifications.when(() -> Notification.show(
                    anyString(), eq(4000), eq(Notification.Position.BOTTOM_START)))
                    .thenReturn(notification);

            ButtonKt._click(submit);

            notifications.verify(() -> Notification.show(
                    INVALID_CREDENTIALS, 4000, Notification.Position.BOTTOM_START));
            verify(notification).addThemeVariants(NotificationVariant.LUMO_ERROR);
        }
    }

    @Test
    void successfulLoginNavigatesToAcaraDashboard() throws Exception {
        setupRoutes();
        AuthUseCase authUseCase = mock(AuthUseCase.class);
        IUserRepository userRepository = mock(IUserRepository.class);
        User user = new User(17, "pengguna", "hash", "Pengguna Uji", Role.USER, null);
        when(authUseCase.login(anyString(), anyString())).thenReturn(user);

        LoginView view = new LoginView(authUseCase, userRepository);
        UI.getCurrent().add(view);
        Button submit = findById(view, "login-submit", Button.class);
        UI navigationUi = mock(UI.class);

        try (MockedStatic<UI> currentUi = mockStatic(UI.class, org.mockito.Answers.CALLS_REAL_METHODS)) {
            currentUi.when(UI::getCurrent).thenReturn(navigationUi);
            ButtonKt._click(submit);
            verify(navigationUi).navigate(AcaraView.class);
        }
    }

    @Test
    private static <T extends Component> T findById(Component root, String id, Class<T> type) {
        if (type.isInstance(root) && root.getId().filter(id::equals).isPresent()) {
            return type.cast(root);
        }
        for (Component child : root.getChildren().toList()) {
            T found = findById(child, id, type);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private static void setupRoutes() {
        MockVaadin.setup(new Routes(
                java.util.Set.of(LoginView.class, RegisterView.class, AcaraView.class),
                java.util.Set.of(),
                true
        ));
    }
}

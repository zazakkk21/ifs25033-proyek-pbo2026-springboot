package org.delcom.ifs25033springbootkepanitiaan.framework.view;

import com.github.mvysny.kaributesting.v10.MockVaadin;
import com.github.mvysny.kaributesting.v10.Routes;
import com.vaadin.flow.component.UI;
import org.delcom.ifs25033springbootkepanitiaan.adapter.storage.FileStorage;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.AcaraSortOption;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Role;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.RingkasanAcara;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.User;
import org.delcom.ifs25033springbootkepanitiaan.usecase.AcaraUseCase;
import org.delcom.ifs25033springbootkepanitiaan.framework.auth.AuthSession;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AcaraViewKaribuTests {

    @AfterEach
    void tearDown() {
        MockVaadin.tearDown();
    }

    @Test
    void loadsDashboardForAuthenticatedUser() {
        MockVaadin.setup(new Routes(
                java.util.Set.of(LoginView.class, RegisterView.class, AcaraView.class),
                java.util.Set.of(),
                true
        ));
        User user = new User(23, "panitia", "hash", "Panitia Uji", Role.USER, null);
        AuthSession.login(user);

        AcaraUseCase acaraUseCase = mock(AcaraUseCase.class);
        when(acaraUseCase.listAcara(anyInt(), anyString(), any(AcaraSortOption.class))).thenReturn(List.of());
        when(acaraUseCase.ringkasan(anyInt(), any())).thenReturn(new RingkasanAcara(0, 0, 0, 0));

        AcaraView view = new AcaraView(
                acaraUseCase,
                Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC),
                mock(FileStorage.class)
        );
        UI.getCurrent().add(view);

        assertNotNull(view);
        verify(acaraUseCase).listAcara(23, "", AcaraSortOption.TERBARU);
        verify(acaraUseCase).ringkasan(anyInt(), any());
    }
}

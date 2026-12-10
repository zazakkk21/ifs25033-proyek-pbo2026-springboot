package org.delcom.ifs25033springbootkepanitiaan.framework.auth;

import com.github.mvysny.kaributesting.v10.MockVaadin;
import com.vaadin.flow.server.VaadinRequest;
import com.vaadin.flow.server.VaadinResponse;
import com.vaadin.flow.server.VaadinService;
import jakarta.servlet.http.Cookie;
import org.delcom.ifs25033springbootkepanitiaan.adapter.repository.UserRepository;
import org.delcom.ifs25033springbootkepanitiaan.adapter.security.HmacSessionTokenService;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Role;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthSessionTokenTests {
    private static final byte[] SECRET = "a-session-test-key-longer-than-32-bytes".getBytes();

    @AfterEach
    void tearDown() {
        AuthSession.configure(null);
        MockVaadin.tearDown();
    }

    @Test
    void loginWritesSignedHttpOnlyLaxCookieWithHttpsSecurity() {
        MockVaadin.setup();
        AuthSession.configure(new HmacSessionTokenService(SECRET));
        VaadinRequest request = mock(VaadinRequest.class);
        VaadinResponse response = mock(VaadinResponse.class);
        when(request.isSecure()).thenReturn(true);

        try (MockedStatic<VaadinService> service = mockService(request, response)) {
            AuthSession.login(new User(17, "user", "hash", "Nama", Role.USER, null));
        }

        ArgumentCaptor<Cookie> cookieCaptor = ArgumentCaptor.forClass(Cookie.class);
        verify(response).addCookie(cookieCaptor.capture());
        Cookie cookie = cookieCaptor.getValue();
        assertEquals("/", cookie.getPath());
        assertTrue(cookie.isHttpOnly());
        assertTrue(cookie.getSecure());
        assertEquals("Lax", cookie.getAttribute("SameSite"));
        assertEquals(60 * 60 * 24 * 7, cookie.getMaxAge());
        assertTrue(new HmacSessionTokenService(SECRET)
                .verify(cookie.getValue(), Instant.now()).isPresent());
    }

    @Test
    void restoresUserOnlyFromValidSignedCookie() {
        MockVaadin.setup();
        HmacSessionTokenService tokenService = new HmacSessionTokenService(SECRET);
        AuthSession.configure(tokenService);
        User user = new User(23, "user", "hash", "Nama", Role.USER, null);
        UserRepository repository = new UserRepository();
        repository.save(user);
        VaadinRequest request = mock(VaadinRequest.class);
        VaadinResponse response = mock(VaadinResponse.class);
        when(request.getCookies()).thenReturn(new Cookie[]{
                new Cookie("kepanitiaan_uid", tokenService.issue(23, Instant.now().plusSeconds(120)))
        });

        try (MockedStatic<VaadinService> service = mockService(request, response)) {
            assertEquals(Optional.of(user), AuthSession.currentUser(repository));
        }

        verify(response).addCookie(org.mockito.ArgumentMatchers.any(Cookie.class));
    }

    @Test
    void rejectsLegacyOrInvalidCookieAndClearsItWhenServiceIsUnavailable() {
        MockVaadin.setup();
        AuthSession.configure(null);
        UserRepository repository = new UserRepository();
        VaadinRequest request = mock(VaadinRequest.class);
        VaadinResponse response = mock(VaadinResponse.class);
        when(request.getCookies()).thenReturn(new Cookie[]{
                new Cookie("kepanitiaan_uid", "17")
        });

        try (MockedStatic<VaadinService> service = mockService(request, response)) {
            assertTrue(AuthSession.currentUser(repository).isEmpty());
        }

        ArgumentCaptor<Cookie> cookieCaptor = ArgumentCaptor.forClass(Cookie.class);
        verify(response).addCookie(cookieCaptor.capture());
        assertEquals("", cookieCaptor.getValue().getValue());
        assertEquals(0, cookieCaptor.getValue().getMaxAge());
        assertFalse(cookieCaptor.getValue().getSecure());
    }

    @Test
    void honorsForwardedHttpsHeaderWhenSettingSecureCookie() {
        MockVaadin.setup();
        AuthSession.configure(new HmacSessionTokenService(SECRET));
        VaadinRequest request = mock(VaadinRequest.class);
        VaadinResponse response = mock(VaadinResponse.class);
        when(request.getHeader("X-Forwarded-Proto")).thenReturn("https");

        try (MockedStatic<VaadinService> service = mockService(request, response)) {
            AuthSession.login(new User(5, "user", "hash", "Nama", Role.USER, null));
        }

        ArgumentCaptor<Cookie> cookieCaptor = ArgumentCaptor.forClass(Cookie.class);
        verify(response).addCookie(cookieCaptor.capture());
        assertTrue(cookieCaptor.getValue().getSecure());
    }

    private static MockedStatic<VaadinService> mockService(VaadinRequest request, VaadinResponse response) {
        MockedStatic<VaadinService> service = mockStatic(VaadinService.class, CALLS_REAL_METHODS);
        service.when(VaadinService::getCurrentRequest).thenReturn(request);
        service.when(VaadinService::getCurrentResponse).thenReturn(response);
        return service;
    }
}

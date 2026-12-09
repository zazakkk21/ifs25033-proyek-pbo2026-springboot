package org.delcom.ifs25033springbootkepanitiaan.domain.entity;

import org.junit.jupiter.api.Test;

import java.io.Serializable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserTests {

    @Test
    void exposesConstructorValuesAndReportsRole() {
        User admin = new User(1, "admin", "hash", "Admin Kampus", Role.ADMIN, "admin.png");
        User regular = new User(2, "user", "user-hash", "Pengguna", Role.USER, null);

        assertEquals(1, admin.getId());
        assertEquals("admin", admin.getUsername());
        assertEquals("hash", admin.getPasswordHash());
        assertEquals("Admin Kampus", admin.getFullName());
        assertEquals(Role.ADMIN, admin.getRole());
        assertEquals("admin.png", admin.getPhotoPath());
        assertTrue(admin.isAdmin());
        assertFalse(regular.isAdmin());
        assertTrue(Serializable.class.isAssignableFrom(User.class));
    }

    @Test
    void changeMethodsUpdateMutableValues() {
        User user = new User(3, "user", "old-hash", "Nama Lama", Role.USER, null);

        user.changeFullName("Nama Baru");
        user.changePasswordHash("new-hash");
        user.changePhotoPath("photo.png");

        assertEquals("Nama Baru", user.getFullName());
        assertEquals("new-hash", user.getPasswordHash());
        assertEquals("photo.png", user.getPhotoPath());
    }
}

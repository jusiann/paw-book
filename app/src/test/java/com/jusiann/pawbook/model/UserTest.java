package com.jusiann.pawbook.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class UserTest {
    @Test
    public void guestIsDetectedById() {
        assertTrue(new User(User.GUEST_ID, "", "").isGuest());
        assertFalse(new User("2c0ad938", "ali@example.com", "Ali").isGuest());
    }

    @Test
    public void displayNameFallsBackToEmail() {
        assertEquals("Ali", new User("1", "ali@example.com", "Ali").getDisplayName());
        assertEquals("ali", new User("1", "ali@example.com", "").getDisplayName());
    }
}

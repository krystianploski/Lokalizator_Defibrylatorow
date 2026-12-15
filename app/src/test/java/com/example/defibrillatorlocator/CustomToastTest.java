package com.example.defibrillatorlocator;

import com.example.defibrillatorlocator.util.CustomToast;

import org.junit.Test;
import static org.junit.Assert.*;

public class CustomToastTest {

    @Test
    public void testCustomToastClassExists() {
        assertNotNull(CustomToast.class);
    }

    @Test
    public void testCustomToastNullContextHandling() {
        // Verify null context or null message does not throw exceptions
        try {
            CustomToast.show(null, "Test Message");
            CustomToast.show(null, "Test Message", 1);
            CustomToast.show(null, null, 1);
        } catch (Exception e) {
            fail("CustomToast show should handle null inputs gracefully without throwing.");
        }
    }
}
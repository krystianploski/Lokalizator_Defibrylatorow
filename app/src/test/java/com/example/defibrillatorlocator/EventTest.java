package com.example.defibrillatorlocator;

import com.example.defibrillatorlocator.util.Event;

import org.junit.Test;

import static org.junit.Assert.*;

public class EventTest {

    @Test
    public void testEventContentHandledOnce() {
        Event<String> event = new Event<>("Hello Toast");

        assertFalse(event.hasBeenHandled());
        assertEquals("Hello Toast", event.getContentIfNotHandled());

        assertTrue(event.hasBeenHandled());
        assertNull(event.getContentIfNotHandled());
    }

    @Test
    public void testPeekContentDoesNotMarkHandled() {
        Event<String> event = new Event<>("Peek Message");

        assertEquals("Peek Message", event.peekContent());
        assertFalse(event.hasBeenHandled());

        assertEquals("Peek Message", event.getContentIfNotHandled());
        assertTrue(event.hasBeenHandled());
    }
}
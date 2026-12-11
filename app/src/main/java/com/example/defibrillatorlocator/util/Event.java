package com.example.defibrillatorlocator.util;

/**
 * Used as a wrapper for data that is exposed via LiveData that represents an event.
 * Ensures the event content is handled only once, preventing re-triggering on configuration changes.
 *
 * @param <T> event content type
 */
public class Event<T> {

    private final T content;
    private boolean hasBeenHandled = false;

    public Event(T content) {
        this.content = content;
    }

    /**
     * Returns the content and prevents its use again.
     */
    public T getContentIfNotHandled() {
        if (hasBeenHandled) {
            return null;
        } else {
            hasBeenHandled = true;
            return content;
        }
    }

    /**
     * Returns the content, even if it's already been handled.
     */
    public T peekContent() {
        return content;
    }

    public boolean hasBeenHandled() {
        return hasBeenHandled;
    }
}
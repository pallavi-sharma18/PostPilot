package com.flourish.postpilot.ai_service.auth;

/** Holds the authenticated user id (from the X-User-Id header) for the current request thread. */
public class UserContextHolder {

    private static final ThreadLocal<Long> CURRENT = new ThreadLocal<>();

    public static void setCurrentUserId(Long id) {
        CURRENT.set(id);
    }

    public static Long getCurrentUserId() {
        return CURRENT.get();
    }

    public static void clear() {
        CURRENT.remove();
    }
}

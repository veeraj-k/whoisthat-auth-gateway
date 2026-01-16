package com.whoisthat.auth.context;

public class UserContext {

    private static final ThreadLocal<UserContext> currentUser = new ThreadLocal<>();

    public Long userId;
    public String username;

    public static void set(UserContext ctx) {
        currentUser.set(ctx);
    }

    public static UserContext get() {
        return currentUser.get();
    }

    public static void clear() {
        currentUser.remove();
    }
}
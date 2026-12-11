package com.taskflow.util;

import org.springframework.security.core.context.SecurityContextHolder;

public final class CurrentUser {
    private CurrentUser() {}
    public static String id() { return (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal(); }
}

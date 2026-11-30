package com.example.TTCS.config;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;

public final class Access {

    private Access() {
    }

    public static boolean isAdmin(Authentication user) {
        return user.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }

    public static void requireSelfOrAdmin(Authentication user, String msv) {
        if (!isAdmin(user) && !user.getName().equalsIgnoreCase(msv)) {
            throw new AccessDeniedException("Không có quyền truy cập dữ liệu của sinh viên khác.");
        }
    }
}

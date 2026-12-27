package com.cosmeticstore.dto;

import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccount;

public record EmployeeListItem(
        String id,
        String username,
        String fullName,
        String email,
        String role,
        boolean enabled) {

    public static EmployeeListItem from(UserAccount account) {
        String role = account.hasRole(Role.of("MANAGER")) ? "MANAGER"
                : account.hasRole(Role.of("STAFF")) ? "STAFF" : "OTHER";
        return new EmployeeListItem(
                account.getId().toString(),
                account.getUsername(),
                fullName(account),
                account.getEmail(),
                role,
                account.isEnabled());
    }

    public static String fullName(UserAccount account) {
        String first = account.getFirstname();
        String last = account.getLastname();
        if (first != null && !first.isBlank() && last != null && !last.isBlank()) {
            return (first.trim() + " " + last.trim()).trim();
        }
        if (first != null && !first.isBlank()) return first.trim();
        if (last != null && !last.isBlank()) return last.trim();
        return "";
    }
}

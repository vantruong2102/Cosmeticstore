package com.cosmeticstore.service;

import com.cosmeticstore.dto.EmployeeCreateForm;
import com.cosmeticstore.dto.EmployeeEditForm;
import com.cosmeticstore.dto.EmployeeListItem;
import org.salespointframework.useraccount.Password.UnencryptedPassword;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccount.UserAccountIdentifier;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.Locale;

@Service
public class EmployeeManagementService {
    private final UserAccountManagement accounts;

    public EmployeeManagementService(UserAccountManagement accounts) {
        this.accounts = accounts;
    }

    @Transactional(readOnly = true)
    public Page<EmployeeListItem> search(String query, String role, String status, Pageable pageable) {
        String keyword = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        String roleFilter = role == null ? "" : role.trim().toUpperCase(Locale.ROOT);
        String statusFilter = status == null ? "" : status.trim().toLowerCase(Locale.ROOT);

        var filtered = accounts.findAll().stream()
                .filter(account -> keyword.isEmpty()
                        || account.getUsername().toLowerCase(Locale.ROOT).contains(keyword)
                        || EmployeeListItem.fullName(account).toLowerCase(Locale.ROOT).contains(keyword))
                .filter(account -> roleFilter.isEmpty()
                        || ("MANAGER".equals(roleFilter) && account.hasRole(Role.of("MANAGER")))
                        || ("STAFF".equals(roleFilter) && account.hasRole(Role.of("STAFF"))))
                .filter(account -> statusFilter.isEmpty()
                        || ("active".equals(statusFilter) && account.isEnabled())
                        || ("locked".equals(statusFilter) && !account.isEnabled()))
                .sorted(Comparator.comparing(UserAccount::getUsername, String.CASE_INSENSITIVE_ORDER))
                .map(EmployeeListItem::from)
                .toList();

        int from = (int) Math.min(pageable.getOffset(), filtered.size());
        int to = (int) Math.min(from + pageable.getPageSize(), filtered.size());
        return new PageImpl<>(filtered.subList(from, to), pageable, filtered.size());
    }

    @Transactional(readOnly = true)
    public UserAccount findById(String id) {
        return accounts.get(UserAccountIdentifier.of(id))
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản nhân viên."));
    }

    @Transactional
    public UserAccount create(EmployeeCreateForm form) {
        String username = form.getUsername().trim();
        if (form.getPassword() == null || form.getPassword().length() < 8) {
            throw new IllegalArgumentException("Mật khẩu phải có ít nhất 8 ký tự.");
        }
        if (!form.getPassword().equals(form.getPasswordConfirm())) {
            throw new IllegalArgumentException("Hai mật khẩu không khớp.");
        }
        if (accounts.findByUsername(username).isPresent()) {
            throw new IllegalArgumentException("Username đã tồn tại.");
        }
        String email = normalizeOptional(form.getEmail());
        ensureEmailUnique(email, null);

        UserAccount account = email == null
                ? accounts.create(username, UnencryptedPassword.of(form.getPassword()), Role.of("STAFF"))
                : accounts.create(username, UnencryptedPassword.of(form.getPassword()), email, Role.of("STAFF"));
        setFullName(account, form.getFullName());
        return accounts.save(account);
    }

    @Transactional
    public UserAccount updateProfile(String id, EmployeeEditForm form) {
        UserAccount account = findById(id);
        String email = normalizeOptional(form.getEmail());
        ensureEmailUnique(email, account.getId());
        setFullName(account, form.getFullName());
        account.setEmail(email);
        return accounts.save(account);
    }

    @Transactional
    public void toggleStatus(String id, String currentUsername) {
        UserAccount account = findById(id);
        if (account.hasRole(Role.of("MANAGER"))) {
            throw new IllegalArgumentException("Không thể khóa tài khoản Manager.");
        }
        if (account.getUsername().equalsIgnoreCase(currentUsername)) {
            throw new IllegalArgumentException("Không thể khóa tài khoản đang đăng nhập.");
        }
        if (account.isEnabled()) accounts.disable(account.getId());
        else {
            account.setEnabled(true);
            accounts.save(account);
        }
    }

    @Transactional
    public void resetPassword(String id, String password, String passwordConfirm) {
        if (!password.equals(passwordConfirm)) {
            throw new IllegalArgumentException("Hai mật khẩu xác nhận không khớp.");
        }
        if (password.length() < 8) {
            throw new IllegalArgumentException("Mật khẩu phải có ít nhất 8 ký tự.");
        }
        UserAccount account = findById(id);
        accounts.changePassword(account, UnencryptedPassword.of(password));
    }

    private void ensureEmailUnique(String email, UserAccountIdentifier currentId) {
        if (email == null) return;
        boolean duplicate = accounts.findAll().stream()
                .filter(account -> currentId == null || !account.getId().equals(currentId))
                .anyMatch(account -> email.equalsIgnoreCase(account.getEmail()));
        if (duplicate) throw new IllegalArgumentException("Email đã tồn tại.");
    }

    private void setFullName(UserAccount account, String fullName) {
        String name = fullName.trim().replaceAll("\\s+", " ");
        account.setFirstname(name);
        account.setLastname(null);
    }

    private static String normalizeOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}

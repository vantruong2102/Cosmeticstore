package com.cosmeticstore.config;

import org.salespointframework.core.DataInitializer;
import org.salespointframework.useraccount.Password.UnencryptedPassword;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Tạo tài khoản mẫu idempotent chỉ trong profile dev; Salespoint mã hóa mật khẩu khi lưu. */
@Component
@Profile("dev")
public class DevelopmentAccountInitializer implements DataInitializer {

    private final UserAccountManagement userAccountManagement;
    private final String managerUsername;
    private final String managerPassword;
    private final String staffUsername;
    private final String staffPassword;

    public DevelopmentAccountInitializer(
            UserAccountManagement userAccountManagement,
            @Value("${cosmeticstore.sample-accounts.manager.username}") String managerUsername,
            @Value("${cosmeticstore.sample-accounts.manager.password}") String managerPassword,
            @Value("${cosmeticstore.sample-accounts.staff.username}") String staffUsername,
            @Value("${cosmeticstore.sample-accounts.staff.password}") String staffPassword) {
        this.userAccountManagement = userAccountManagement;
        this.managerUsername = managerUsername;
        this.managerPassword = managerPassword;
        this.staffUsername = staffUsername;
        this.staffPassword = staffPassword;
    }

    @Override
    public void initialize() {
        if (userAccountManagement.findByUsername(managerUsername).isEmpty()) {
            userAccountManagement.create(
                    managerUsername, UnencryptedPassword.of(managerPassword), Role.of("MANAGER"));
        }

        if (userAccountManagement.findByUsername(staffUsername).isEmpty()) {
            userAccountManagement.create(
                    staffUsername, UnencryptedPassword.of(staffPassword), Role.of("STAFF"));
        }
    }
}

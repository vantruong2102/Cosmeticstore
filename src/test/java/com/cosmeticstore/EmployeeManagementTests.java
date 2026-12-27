package com.cosmeticstore;

import com.cosmeticstore.service.EmployeeManagementService;
import org.junit.jupiter.api.Test;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
class EmployeeManagementTests {
    @Autowired private MockMvc mockMvc;
    @Autowired private UserAccountManagement accounts;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private EmployeeManagementService employeeService;

    @Test
    void managerCanViewAndCreateStaffAccount() throws Exception {
        MockHttpSession manager = loginAs("manager", "ManagerDev123!");
        String username = "staff.employee";
        mockMvc.perform(get("/manager/employees").session(manager))
                .andExpect(status().isOk())
                .andExpect(view().name("employees/list"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Quản lý nhân viên")));

        mockMvc.perform(post("/manager/employees/create").with(csrf()).session(manager)
                        .param("username", username)
                        .param("fullName", "Nhân viên Kiểm thử")
                        .param("email", "employee@example.com")
                        .param("password", "StaffNew123!")
                        .param("passwordConfirm", "StaffNew123!"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/manager/employees"));

        UserAccount account = accounts.findByUsername(username).orElseThrow();
        assertTrue(account.hasRole(Role.of("STAFF")));
        assertTrue(account.isEnabled());
        assertNotEquals("StaffNew123!", account.getPassword().toString());
        assertTrue(passwordEncoder.matches("StaffNew123!", account.getPassword().toString()));
    }

    @Test
    void createRejectsDuplicateUsernameAndPasswordMismatch() throws Exception {
        MockHttpSession manager = loginAs("manager", "ManagerDev123!");
        mockMvc.perform(post("/manager/employees/create").with(csrf()).session(manager)
                        .param("username", "staff")
                        .param("fullName", "Nhân viên trùng")
                        .param("password", "Valid123!")
                        .param("passwordConfirm", "Valid123!"))
                .andExpect(status().isOk())
                .andExpect(view().name("employees/create"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Username đã tồn tại")));

        mockMvc.perform(post("/manager/employees/create").with(csrf()).session(manager)
                        .param("username", "mismatch.employee")
                        .param("fullName", "Nhân viên Mật khẩu")
                        .param("password", "Valid123!")
                        .param("passwordConfirm", "Different123!"))
                .andExpect(status().isOk())
                .andExpect(view().name("employees/create"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Hai mật khẩu không khớp")));
    }

    @Test
    void staffCanEditProfileLockUnlockAndResetPassword() throws Exception {
        MockHttpSession manager = loginAs("manager", "ManagerDev123!");
        mockMvc.perform(post("/manager/employees/create").with(csrf()).session(manager)
                        .param("username", "lock.employee")
                        .param("fullName", "Nhân viên Khóa")
                        .param("email", "lock.employee@example.com")
                        .param("password", "Before123!")
                        .param("passwordConfirm", "Before123!"))
                .andExpect(status().is3xxRedirection());

        UserAccount account = accounts.findByUsername("lock.employee").orElseThrow();
        String id = account.getId().toString();

        mockMvc.perform(post("/manager/employees/" + id + "/edit").with(csrf()).session(manager)
                        .param("fullName", "Nhân viên Đã Sửa")
                        .param("email", "edited.employee@example.com"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/manager/employees/" + id));
        assertEquals("Nhân viên Đã Sửa", accounts.findByUsername("lock.employee").orElseThrow().getFirstname());

        mockMvc.perform(post("/manager/employees/" + id + "/toggle-status").with(csrf()).session(manager))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/manager/employees"));
        assertFalse(accounts.findByUsername("lock.employee").orElseThrow().isEnabled());

        mockMvc.perform(post("/login").with(csrf()).param("username", "lock.employee").param("password", "Before123!"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));

        mockMvc.perform(post("/manager/employees/" + id + "/toggle-status").with(csrf()).session(manager))
                .andExpect(status().is3xxRedirection());
        assertTrue(accounts.findByUsername("lock.employee").orElseThrow().isEnabled());

        mockMvc.perform(post("/manager/employees/" + id + "/reset-password").with(csrf()).session(manager)
                        .param("password", "AfterReset123!")
                        .param("passwordConfirm", "AfterReset123!"))
                .andExpect(status().is3xxRedirection());
        UserAccount reset = accounts.findByUsername("lock.employee").orElseThrow();
        assertTrue(passwordEncoder.matches("AfterReset123!", reset.getPassword().toString()));
        assertTrue(loginAs("lock.employee", "AfterReset123!") != null);
    }

    @Test
    void staffCannotManageEmployeesAndCannotLockManager() throws Exception {
        MockHttpSession staff = loginAs("staff", "StaffDev123!");
        mockMvc.perform(get("/manager/employees").session(staff))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/manager/employees/create").with(csrf()).session(staff)
                        .param("username", "forbidden")
                        .param("fullName", "Không cho phép")
                        .param("password", "Valid123!")
                        .param("passwordConfirm", "Valid123!"))
                .andExpect(status().isForbidden());

        UserAccount manager = accounts.findByUsername("manager").orElseThrow();
        mockMvc.perform(post("/manager/employees/" + manager.getId() + "/toggle-status").with(csrf())
                        .session(loginAs("manager", "ManagerDev123!")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/manager/employees"));
        assertTrue(accounts.findByUsername("manager").orElseThrow().isEnabled());
    }

    private MockHttpSession loginAs(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/login").with(csrf())
                        .param("username", username).param("password", password))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }
}

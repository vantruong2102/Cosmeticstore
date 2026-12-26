package com.cosmeticstore;

import org.junit.jupiter.api.Test;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

/** Kiểm tra tích hợp cơ bản: Spring Boot và cấu hình Salespoint nạp được. */
@SpringBootTest
@AutoConfigureMockMvc
class CosmeticStoreApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserAccountManagement userAccountManagement;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void homePageIsPublicAndLoads() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("home"));
    }

    @Test
    void loginPageRendersWithCsrfProtectedForm() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("_csrf")));
    }

    @Test
    void developmentAccountsAreCreatedWithEncodedPasswords() {
        var manager = userAccountManagement.findByUsername("manager").orElseThrow();
        var staff = userAccountManagement.findByUsername("staff").orElseThrow();

        assertTrue(manager.hasRole(org.salespointframework.useraccount.Role.of("MANAGER")));
        assertTrue(staff.hasRole(org.salespointframework.useraccount.Role.of("STAFF")));
        assertNotEquals("ManagerDev123!", manager.getPassword().toString());
        assertTrue(passwordEncoder.matches("ManagerDev123!", manager.getPassword().toString()));
    }

    @Test
    void managerCanAuthenticateAndAccessManagerArea() throws Exception {
        MockHttpSession session = loginAs("manager", "ManagerDev123!");

        // No business endpoint exists yet; 404 confirms authorization passed the security filter.
        mockMvc.perform(get("/manager/access-check").session(session))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/staff/access-check").session(session))
                .andExpect(status().isNotFound());
    }

    @Test
    void staffCanAuthenticateButCannotAccessManagerArea() throws Exception {
        MockHttpSession session = loginAs("staff", "StaffDev123!");

        mockMvc.perform(get("/manager/access-check").session(session))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/staff/access-check").session(session))
                .andExpect(status().isNotFound());
    }

    @Test
    void failedLoginReturnsToLoginPage() throws Exception {
        mockMvc.perform(post("/login").with(csrf())
                        .param("username", "manager")
                        .param("password", "wrong-password"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void unauthenticatedManagerRequestRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/manager/access-check"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void logoutInvalidatesAccessToProtectedAreas() throws Exception {
        MockHttpSession session = loginAs("staff", "StaffDev123!");

        mockMvc.perform(post("/logout").with(csrf()).session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?logout"));
        mockMvc.perform(get("/staff/access-check").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    private MockHttpSession loginAs(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/login").with(csrf())
                        .param("username", username)
                        .param("password", password))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/home"))
                .andReturn();

        return (MockHttpSession) result.getRequest().getSession(false);
    }
}

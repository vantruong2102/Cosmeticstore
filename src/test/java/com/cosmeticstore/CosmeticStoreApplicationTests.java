package com.cosmeticstore;

import com.cosmeticstore.service.CosmeticProductService;
import com.cosmeticstore.repository.CosmeticProductCatalog;
import com.cosmeticstore.model.CosmeticProduct;
import com.cosmeticstore.model.ProductStatus;
import org.junit.jupiter.api.Test;
import org.salespointframework.useraccount.UserAccountManagement;
import org.salespointframework.core.DataInitializer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/** Kiểm thử ứng dụng, tích hợp Catalog sản phẩm và phân quyền ở server. */
@SpringBootTest
@AutoConfigureMockMvc
class CosmeticStoreApplicationTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserAccountManagement userAccountManagement;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private CosmeticProductService productService;
    @Autowired private CosmeticProductCatalog productCatalog;
    @Autowired @Qualifier("developmentProductInitializer") private DataInitializer developmentProductInitializer;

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
    void developmentSeedContainsOneHundredValidUniqueActiveProductsAndIsIdempotent() throws Exception {
        // Chạy lại initializer để xác nhận mã đã tồn tại thì được bỏ qua.
        developmentProductInitializer.initialize();
        developmentProductInitializer.initialize();

        List<CosmeticProduct> seeded = productCatalog.findAll().stream()
                .filter(product -> product.getProductCode() != null && product.getProductCode().matches("MP\\d{3}"))
                .toList();
        Set<String> codes = new HashSet<>();
        for (CosmeticProduct product : seeded) {
            codes.add(product.getProductCode());
            assertTrue(product.getName() != null && !product.getName().isBlank());
            assertTrue(product.getBrand() != null && !product.getBrand().isBlank());
            assertTrue(product.getBrandEntity() != null, "Every seeded product must reference a managed Brand.");
            assertTrue(product.getCategories() != null && !product.getCategories().isEmpty());
            assertTrue(product.getPrice().getNumber().numberValue(BigDecimal.class).signum() > 0);
            assertTrue(product.getVolume() != null && !product.getVolume().isBlank());
            int productNumber = Integer.parseInt(product.getProductCode().substring(2));
            assertTrue(product.getImagePath().startsWith("https://images.pexels.com/photos/"));
            assertEquals(ProductStatus.ACTIVE, product.getStatus());
        }
        assertEquals(100, seeded.size());
        assertEquals(100, codes.size());
    }

    @Test
    void productImagePlaceholderIsServedAndShownInProductViews() throws Exception {
        mockMvc.perform(get("/images/products/placeholder.svg"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("image/svg+xml"));
MockHttpSession manager = loginAs("manager", "ManagerDev123!");
        mockMvc.perform(get("/staff/products").session(manager))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("product-thumb")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("/images/products/placeholder.svg")));
        mockMvc.perform(get("/manager/products/new").session(manager))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("form-image-preview")));
    }

    @Test
    void managerCanSeeSeededCatalogOnProductList() throws Exception {
        MockHttpSession session = loginAs("manager", "ManagerDev123!");
        mockMvc.perform(get("/staff/products").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("https://images.pexels.com/photos/")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Trang 1/")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Trang sau")));
        mockMvc.perform(get("/staff/products").param("page", "1").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Trang 2/")));
        mockMvc.perform(get("/staff/products").param("page", "9999").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Trang trước")));
        for (String code : new String[] {"MP001", "MP100"}) {
            mockMvc.perform(get("/staff/products").param("q", code).session(session))
                    .andExpect(status().isOk())
                    .andExpect(content().string(org.hamcrest.Matchers.containsString("/staff/products/" + code)));
        }
    }

    @Test
    void managerCanAuthenticateAndAccessProductManagement() throws Exception {
        MockHttpSession session = loginAs("manager", "ManagerDev123!");
        mockMvc.perform(get("/manager/products/new").session(session))
                .andExpect(status().isOk()).andExpect(view().name("products/form"));
        mockMvc.perform(get("/staff/products").session(session))
                .andExpect(status().isOk()).andExpect(view().name("products/list"));
    }

    @Test
    void staffCanReadProductsButCannotAccessManagerArea() throws Exception {
        MockHttpSession session = loginAs("staff", "StaffDev123!");
        mockMvc.perform(get("/manager/products/new").session(session)).andExpect(status().isForbidden());
        mockMvc.perform(get("/staff/products").session(session))
                .andExpect(status().isOk()).andExpect(view().name("products/list"));
    }

    @Test
    void failedLoginReturnsToLoginPage() throws Exception {
        mockMvc.perform(post("/login").with(csrf()).param("username", "manager").param("password", "wrong-password"))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void unauthenticatedProtectedRequestRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/staff/products")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
    }

    @Test
    void logoutInvalidatesAccessToProtectedAreas() throws Exception {
        MockHttpSession session = loginAs("staff", "StaffDev123!");
        mockMvc.perform(post("/logout").with(csrf()).session(session))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login?logout"));
        mockMvc.perform(get("/staff/products").session(session)).andExpect(status().is3xxRedirection());
    }

    @Test
    void managerCanCreateEditAndDiscontinueProduct() throws Exception {
        MockHttpSession session = loginAs("manager", "ManagerDev123!");
        String code = uniqueCode();
        mockMvc.perform(post("/manager/products").with(csrf()).session(session).params(validParams(code, "Serum ban đầu")))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/staff/products/" + code));
        mockMvc.perform(get("/staff/products/" + code).session(session)).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Serum ban đầu")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("category-chip")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Chăm sóc da")))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Streamable$$Lambda"))));

        mockMvc.perform(post("/manager/products/" + code).with(csrf()).session(session).params(validParams(code, "Serum đã sửa")))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/staff/products/" + code));
        mockMvc.perform(get("/staff/products/" + code).session(session)).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Serum đã sửa")));

        mockMvc.perform(post("/manager/products/" + code + "/discontinue").with(csrf()).session(session))
                .andExpect(status().is3xxRedirection());
        assertTrue(productService.findByCode(code).getStatus().name().equals("DISCONTINUED"));
    }

    @Test
    void duplicateProductCodeIsRejected() throws Exception {
        MockHttpSession session = loginAs("manager", "ManagerDev123!");
        String code = uniqueCode();
        postProduct(session, code, "Sản phẩm đầu").andExpect(status().is3xxRedirection());
        mockMvc.perform(post("/manager/products").with(csrf()).session(session).params(validParams(code.toLowerCase(), "Sản phẩm trùng")))
                .andExpect(status().isOk()).andExpect(view().name("products/form"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("đã tồn tại")));
    }

    @Test
    void invalidPricesAndBlankRequiredFieldsAreRejected() throws Exception {
        MockHttpSession session = loginAs("manager", "ManagerDev123!");
        for (String price : new String[]{"0", "-1"}) {
            var params = validParams(uniqueCode(), "Test price");
            params.set("price", price);
            mockMvc.perform(post("/manager/products").with(csrf()).session(session).params(params))
                    .andExpect(status().isOk()).andExpect(view().name("products/form"))
                    .andExpect(content().string(org.hamcrest.Matchers.containsString("lớn hơn 0")));
        }
        var blank = validParams(uniqueCode(), " ");
        blank.set("brand", "");
        blank.set("category", "");
        mockMvc.perform(post("/manager/products").with(csrf()).session(session).params(blank))
                .andExpect(status().isOk()).andExpect(view().name("products/form"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Vui lòng nhập tên sản phẩm.")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Vui lòng chọn thương hiệu.")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Vui lòng chọn hoặc nhập danh mục.")));
    }

    @Test
    void productsCanBeSearchedByNameAndCode() throws Exception {
        MockHttpSession session = loginAs("manager", "ManagerDev123!");
        String code = uniqueCode();
        postProduct(session, code, "Mặt nạ hoa cúc tìm kiếm").andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/staff/products").param("q", "hoa cúc tìm kiếm").session(session))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Mặt nạ hoa cúc tìm kiếm")));
        mockMvc.perform(get("/staff/products").param("q", code.toLowerCase()).session(session))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Mặt nạ hoa cúc tìm kiếm")));
    }

    @Test
    void productFiltersCombineNameCategoryAndBrandWithAndAndCanBeReset() throws Exception {
        MockHttpSession manager = loginAs("manager", "ManagerDev123!");
        createFilterFixture(manager, "FilterOne Serum", "Cocoon", "Serum");
        createFilterFixture(manager, "FilterOne Toner", "Simple", "Toner");
        createFilterFixture(manager, "FilterTwo Serum", "Simple", "Serum");
        createFilterFixture(manager, "FilterTwo Toner", "Cocoon", "Toner");

        assertProductFilter(manager, "filterone", null, null, "FilterOne Serum", "FilterTwo Serum");
        assertProductFilter(manager, null, "Serum", null, "FilterOne Serum", "FilterOne Toner");
        assertProductFilter(manager, null, null, "BR-COCOON", "FilterOne Serum", "FilterOne Toner");
        assertProductFilter(manager, "FilterOne", "Serum", null, "FilterOne Serum", "FilterOne Toner");
        assertProductFilter(manager, "FilterOne", null, "BR-SIMPLE", "FilterOne Toner", "FilterOne Serum");
        assertProductFilter(manager, null, "Serum", "BR-SIMPLE", "FilterTwo Serum", "FilterOne Serum");
        assertProductFilter(manager, "FilterOne", "Serum", "BR-COCOON", "FilterOne Serum", "FilterOne Toner");

        mockMvc.perform(get("/staff/products").param("q", "FilterOne").param("category", "Serum").param("brand", "BR-SIMPLE").session(manager))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Không tìm thấy sản phẩm phù hợp với điều kiện tìm kiếm.")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Tìm thấy 0 sản phẩm")));

        mockMvc.perform(get("/staff/products").param("q", "Filter").session(manager))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("FilterOne Serum")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("FilterTwo Toner")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Tất cả danh mục")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Tất cả thương hiệu")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("href=\"/staff/products\"")));

        MockHttpSession staff = loginAs("staff", "StaffDev123!");
        assertProductFilter(staff, "FilterOne", "Serum", "BR-COCOON", "FilterOne Serum", "FilterOne Toner");
    }

    private void createFilterFixture(MockHttpSession manager, String name, String brand, String category) throws Exception {
        var params = validParams(uniqueCode(), name);
        params.set("brand", "BR-" + brand.toUpperCase(java.util.Locale.ROOT));
        params.set("category", category);
        mockMvc.perform(post("/manager/products").with(csrf()).session(manager).params(params))
                .andExpect(status().is3xxRedirection());
    }

    private void assertProductFilter(MockHttpSession session, String query, String category, String brand,
                                     String expected, String excluded) throws Exception {
        var request = get("/staff/products").session(session);
        if (query != null) request.param("q", query);
        if (category != null) request.param("category", category);
        if (brand != null) request.param("brand", brand);
        mockMvc.perform(request)
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString(expected)))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString(excluded))));
    }

    @Test
    void staffCannotCreateEditOrDiscontinueProducts() throws Exception {
        MockHttpSession manager = loginAs("manager", "ManagerDev123!");
        String code = uniqueCode();
        postProduct(manager, code, "Sản phẩm quyền").andExpect(status().is3xxRedirection());
        MockHttpSession staff = loginAs("staff", "StaffDev123!");

        mockMvc.perform(post("/manager/products").with(csrf()).session(staff).params(validParams(uniqueCode(), "Cấm tạo")))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/manager/products/" + code).with(csrf()).session(staff).params(validParams(code, "Cấm sửa")))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/manager/products/" + code + "/discontinue").with(csrf()).session(staff))
                .andExpect(status().isForbidden());
        assertTrue(productService.findByCode(code).getStatus().name().equals("ACTIVE"));
    }

    private org.springframework.test.web.servlet.ResultActions postProduct(MockHttpSession session, String code, String name) throws Exception {
        return mockMvc.perform(post("/manager/products").with(csrf()).session(session).params(validParams(code, name)));
    }

    private MockHttpSession loginAs(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/login").with(csrf()).param("username", username).param("password", password))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/home")).andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    private static org.springframework.util.MultiValueMap<String, String> validParams(String code, String name) {
        var params = new org.springframework.util.LinkedMultiValueMap<String, String>();
        params.add("productCode", code); params.add("name", name); params.add("brand", "BR-CERAVE");
        params.add("category", "Chăm sóc da"); params.add("price", "125000"); params.add("volume", "50ml");
        params.add("description", "Sản phẩm kiểm thử");
        return params;
    }

    private static String uniqueCode() {
        return "TEST-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}

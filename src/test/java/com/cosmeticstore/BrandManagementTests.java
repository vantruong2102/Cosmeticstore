package com.cosmeticstore;

import com.cosmeticstore.dto.BrandForm;
import com.cosmeticstore.model.Brand;
import com.cosmeticstore.repository.BrandRepository;
import com.cosmeticstore.service.BrandManagementService;
import com.cosmeticstore.service.CosmeticProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.util.LinkedMultiValueMap;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class BrandManagementTests {
    @Autowired private MockMvc mockMvc;
    @Autowired private BrandRepository brands;
    @Autowired private BrandManagementService brandService;
    @Autowired private CosmeticProductService productService;

    @Test
    void managerCanListCreateSearchEditDeactivateAndReactivateBrands() throws Exception {
        MockHttpSession manager = loginAs("manager", "ManagerDev123!");
        mockMvc.perform(get("/manager/brands").session(manager))
                .andExpect(status().isOk()).andExpect(view().name("brands/list"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("CeraVe")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("5")));

        String code = "TST-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String name = "Test Brand " + UUID.randomUUID().toString().substring(0, 6);
        var params = brandParams(code, name);
        mockMvc.perform(post("/manager/brands").with(csrf()).session(manager).params(params))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/manager/brands"));
        assertTrue(brands.findByCodeIgnoreCase(code).isPresent());

        mockMvc.perform(get("/manager/brands").param("q", name.substring(0, 10)).session(manager))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString(name)));

        mockMvc.perform(post("/manager/brands").with(csrf()).session(manager)
                        .params(brandParams(code, "Different Name")))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Mã thương hiệu đã tồn tại.")));
        mockMvc.perform(post("/manager/brands").with(csrf()).session(manager)
                        .params(brandParams("TST-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(), "  cerave  ")))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Tên thương hiệu đã tồn tại.")));

        var edit = brandParams(code, name + " Updated"); edit.set("country", "Japan");
        mockMvc.perform(post("/manager/brands/" + code).with(csrf()).session(manager).params(edit))
                .andExpect(status().is3xxRedirection());
        assertEquals(name + " Updated", brandService.findByCode(code).getName());
        assertEquals("Japan", brandService.findByCode(code).getCountry());

        mockMvc.perform(post("/manager/brands/" + code + "/deactivate").with(csrf()).session(manager))
                .andExpect(status().is3xxRedirection());
        assertFalse(brandService.findByCode(code).isActive());
        mockMvc.perform(post("/manager/brands/" + code + "/activate").with(csrf()).session(manager))
                .andExpect(status().is3xxRedirection());
        assertTrue(brandService.findByCode(code).isActive());
    }

    @Test
    void inactiveBrandCannotBeSelectedButExistingProductsKeepTheirBrand() throws Exception {
        MockHttpSession manager = loginAs("manager", "ManagerDev123!");
        var existing = productService.findByCode("MP001");
        assertEquals("BR-CERAVE", existing.getBrandEntity().getCode());
        brandService.setActive("BR-CERAVE", false);
        try {
            mockMvc.perform(get("/manager/products/new").session(manager))
                    .andExpect(status().isOk())
                    .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("<option value=\"BR-CERAVE\""))));
            var params = new LinkedMultiValueMap<String, String>();
            params.add("productCode", "TEST-INACTIVE-" + UUID.randomUUID().toString().substring(0, 6));
            params.add("name", "Inactive brand test"); params.add("brand", "BR-CERAVE");
            params.add("category", "Serum"); params.add("price", "100000"); params.add("volume", "30ml");
            mockMvc.perform(post("/manager/products").with(csrf()).session(manager).params(params))
                    .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("ngừng hoạt động")));
            assertEquals("CeraVe", productService.findByCode("MP001").getBrand());
            assertEquals("BR-CERAVE", productService.findByCode("MP001").getBrandEntity().getCode());
        } finally {
            brandService.setActive("BR-CERAVE", true);
        }
    }

    @Test
    void managerCreatesProductUsingManagedBrandAndBrandFilterReadsDatabaseRelation() throws Exception {
        MockHttpSession manager = loginAs("manager", "ManagerDev123!");
        String code = "BRAND-PROD-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        var params = new LinkedMultiValueMap<String, String>();
        params.add("productCode", code); params.add("name", "Managed brand product"); params.add("brand", "BR-CERAVE");
        params.add("category", "Serum"); params.add("price", "125000"); params.add("volume", "30ml");
        mockMvc.perform(post("/manager/products").with(csrf()).session(manager).params(params))
                .andExpect(status().is3xxRedirection());
        assertEquals("BR-CERAVE", productService.findByCode(code).getBrandEntity().getCode());
        mockMvc.perform(get("/staff/products").param("brand", "BR-CERAVE").session(manager))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString(code)));
    }
    @Test
    void staffCannotManageBrandsAndCanStillSeeProductBrand() throws Exception {
        MockHttpSession staff = loginAs("staff", "StaffDev123!");
        mockMvc.perform(get("/manager/brands").session(staff)).andExpect(status().isForbidden());
        mockMvc.perform(get("/manager/brands/new").session(staff)).andExpect(status().isForbidden());
        mockMvc.perform(get("/staff/products/MP001").session(staff))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("CeraVe")));
    }

    private MockHttpSession loginAs(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/login").with(csrf()).param("username", username).param("password", password))
                .andExpect(status().is3xxRedirection()).andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    private static LinkedMultiValueMap<String, String> brandParams(String code, String name) {
        var params = new LinkedMultiValueMap<String, String>();
        params.add("code", code); params.add("name", name); params.add("country", ""); params.add("description", "Test brand");
        return params;
    }
}
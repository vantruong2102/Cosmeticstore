package com.cosmeticstore.controller;

import com.cosmeticstore.dto.BrandForm;
import com.cosmeticstore.exception.DuplicateBrandException;
import com.cosmeticstore.service.BrandManagementService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/manager/brands")
public class ManagerBrandController {
    private final BrandManagementService service;
    public ManagerBrandController(BrandManagementService service) { this.service = service; }

    @GetMapping
    public String list(@RequestParam(required = false) String q, Model model) {
        model.addAttribute("items", service.search(q));
        model.addAttribute("query", q == null ? "" : q);
        return "brands/list";
    }

    @GetMapping({"/new", "/create"})
    public String createForm(Model model) {
        model.addAttribute("form", new BrandForm()); model.addAttribute("editing", false);
        return "brands/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") BrandForm form, BindingResult result, Model model,
                         RedirectAttributes redirect) {
        model.addAttribute("editing", false);
        if (result.hasErrors()) return "brands/form";
        try {
            var brand = service.create(form);
            redirect.addFlashAttribute("successMessage", "Đã thêm thương hiệu " + brand.getName() + ".");
            return "redirect:/manager/brands";
        } catch (DuplicateBrandException ex) {
            result.rejectValue(ex.getField(), "duplicate", ex.getMessage()); return "brands/form";
        }
    }

    @GetMapping("/{code}/edit")
    public String editForm(@PathVariable String code, Model model) {
        model.addAttribute("form", BrandForm.from(service.findByCode(code)));
        model.addAttribute("editing", true); model.addAttribute("currentCode", code);
        return "brands/form";
    }

    @PostMapping("/{code}")
    public String update(@PathVariable String code, @Valid @ModelAttribute("form") BrandForm form,
                         BindingResult result, Model model, RedirectAttributes redirect) {
        model.addAttribute("editing", true); model.addAttribute("currentCode", code);
        if (result.hasErrors()) return "brands/form";
        try {
            var brand = service.update(code, form);
            redirect.addFlashAttribute("successMessage", "Đã cập nhật thương hiệu " + brand.getName() + ".");
            return "redirect:/manager/brands";
        } catch (DuplicateBrandException ex) {
            result.rejectValue(ex.getField(), "duplicate", ex.getMessage()); return "brands/form";
        }
    }

    @PostMapping("/{code}/deactivate")
    public String deactivate(@PathVariable String code, RedirectAttributes redirect) {
        service.setActive(code, false); redirect.addFlashAttribute("successMessage", "Đã ngừng hoạt động thương hiệu " + code + ".");
        return "redirect:/manager/brands";
    }

    @PostMapping("/{code}/activate")
    public String activate(@PathVariable String code, RedirectAttributes redirect) {
        service.setActive(code, true); redirect.addFlashAttribute("successMessage", "Đã kích hoạt thương hiệu " + code + ".");
        return "redirect:/manager/brands";
    }
}
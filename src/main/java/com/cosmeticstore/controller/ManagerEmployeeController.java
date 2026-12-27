package com.cosmeticstore.controller;

import com.cosmeticstore.dto.EmployeeCreateForm;
import com.cosmeticstore.dto.EmployeeEditForm;
import com.cosmeticstore.dto.EmployeeListItem;
import com.cosmeticstore.dto.ResetPasswordForm;
import com.cosmeticstore.service.EmployeeManagementService;
import jakarta.validation.Valid;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.Role;
import org.springframework.data.domain.PageRequest;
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

import java.security.Principal;

@Controller
@RequestMapping("/manager/employees")
public class ManagerEmployeeController {
    private final EmployeeManagementService service;

    public ManagerEmployeeController(EmployeeManagementService service) {
        this.service = service;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(required = false) String role,
                       @RequestParam(required = false) String status,
                       @RequestParam(defaultValue = "0") int page,
                       Model model) {
        int safePage = Math.max(page, 0);
        var employees = service.search(q, role, status, PageRequest.of(safePage, 10));
        model.addAttribute("employees", employees);
        model.addAttribute("query", q == null ? "" : q);
        model.addAttribute("selectedRole", role == null ? "" : role);
        model.addAttribute("selectedStatus", status == null ? "" : status);
        return "employees/list";
    }

    @GetMapping("/create")
    public String createForm(Model model) {
        model.addAttribute("form", new EmployeeCreateForm());
        return "employees/create";
    }

    @PostMapping("/create")
    public String create(@Valid @ModelAttribute("form") EmployeeCreateForm form,
                         BindingResult result, Model model, RedirectAttributes redirect) {
        if (!form.getPassword().equals(form.getPasswordConfirm())) {
            result.rejectValue("passwordConfirm", "passwordMismatch", "Hai mật khẩu không khớp.");
        }
        if (result.hasErrors()) return "employees/create";
        try {
            service.create(form);
            redirect.addFlashAttribute("successMessage", "Đã tạo tài khoản nhân viên " + form.getUsername() + ".");
            return "redirect:/manager/employees";
        } catch (IllegalArgumentException ex) {
            result.reject("employeeError", ex.getMessage());
            return "employees/create";
        }
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable String id, Model model) {
        UserAccount employee = service.findById(id);
        model.addAttribute("employee", employee);
        model.addAttribute("fullName", EmployeeListItem.fullName(employee));
        model.addAttribute("roleLabel", employee.hasRole(Role.of("MANAGER")) ? "MANAGER"
                : employee.hasRole(Role.of("STAFF")) ? "STAFF" : "OTHER");
        return "employees/detail";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable String id, Model model) {
        model.addAttribute("employeeId", id);
        model.addAttribute("form", EmployeeEditForm.from(service.findById(id)));
        return "employees/edit";
    }

    @PostMapping("/{id}/edit")
    public String edit(@PathVariable String id, @Valid @ModelAttribute("form") EmployeeEditForm form,
                       BindingResult result, Model model, RedirectAttributes redirect) {
        model.addAttribute("employeeId", id);
        if (result.hasErrors()) return "employees/edit";
        try {
            service.updateProfile(id, form);
            redirect.addFlashAttribute("successMessage", "Đã cập nhật thông tin nhân viên.");
            return "redirect:/manager/employees/" + id;
        } catch (IllegalArgumentException ex) {
            result.reject("employeeError", ex.getMessage());
            return "employees/edit";
        }
    }

    @PostMapping("/{id}/toggle-status")
    public String toggleStatus(@PathVariable String id, Principal principal, RedirectAttributes redirect) {
        try {
            UserAccount account = service.findById(id);
            boolean wasEnabled = account.isEnabled();
            service.toggleStatus(id, principal.getName());
            redirect.addFlashAttribute("successMessage",
                    wasEnabled ? "Đã khóa tài khoản " + account.getUsername() + "."
                            : "Đã mở khóa tài khoản " + account.getUsername() + ".");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/manager/employees";
    }

    @GetMapping("/{id}/reset-password")
    public String resetPasswordForm(@PathVariable String id, Model model) {
        model.addAttribute("employee", service.findById(id));
        model.addAttribute("form", new ResetPasswordForm());
        return "employees/reset-password";
    }

    @PostMapping("/{id}/reset-password")
    public String resetPassword(@PathVariable String id, @Valid @ModelAttribute("form") ResetPasswordForm form,
                                BindingResult result, Model model, RedirectAttributes redirect) {
        model.addAttribute("employee", service.findById(id));
        if (!form.getPassword().equals(form.getPasswordConfirm())) {
            result.rejectValue("passwordConfirm", "passwordMismatch", "Hai mật khẩu không khớp.");
        }
        if (result.hasErrors()) return "employees/reset-password";
        try {
            service.resetPassword(id, form.getPassword(), form.getPasswordConfirm());
            redirect.addFlashAttribute("successMessage", "Đã đặt lại mật khẩu nhân viên.");
            return "redirect:/manager/employees/" + id;
        } catch (IllegalArgumentException ex) {
            result.reject("employeeError", ex.getMessage());
            return "employees/reset-password";
        }
    }
}

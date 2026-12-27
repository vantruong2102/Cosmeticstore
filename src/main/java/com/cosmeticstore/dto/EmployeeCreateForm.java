package com.cosmeticstore.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class EmployeeCreateForm {
    @NotBlank(message = "Vui lòng nhập username.")
    @Size(max = 100, message = "Username tối đa 100 ký tự.")
    @Pattern(regexp = "[A-Za-z0-9][A-Za-z0-9._-]*", message = "Username chỉ gồm chữ, số, dấu chấm, gạch ngang hoặc gạch dưới.")
    private String username;

    @NotBlank(message = "Vui lòng nhập họ và tên.")
    @Size(max = 200, message = "Họ và tên tối đa 200 ký tự.")
    private String fullName;

    @Email(message = "Email không hợp lệ.")
    @Size(max = 255, message = "Email tối đa 255 ký tự.")
    private String email;

    @NotBlank(message = "Vui lòng nhập mật khẩu.")
    @Size(min = 8, max = 100, message = "Mật khẩu phải có ít nhất 8 ký tự.")
    private String password;

    @NotBlank(message = "Vui lòng nhập lại mật khẩu.")
    private String passwordConfirm;

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getPasswordConfirm() { return passwordConfirm; }
    public void setPasswordConfirm(String passwordConfirm) { this.passwordConfirm = passwordConfirm; }
}

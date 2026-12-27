package com.cosmeticstore.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.salespointframework.useraccount.UserAccount;

public class EmployeeEditForm {
    @NotBlank(message = "Vui lòng nhập họ và tên.")
    @Size(max = 200, message = "Họ và tên tối đa 200 ký tự.")
    private String fullName;

    @Email(message = "Email không hợp lệ.")
    @Size(max = 255, message = "Email tối đa 255 ký tự.")
    private String email;

    public static EmployeeEditForm from(UserAccount account) {
        EmployeeEditForm form = new EmployeeEditForm();
        form.fullName = EmployeeListItem.fullName(account);
        form.email = account.getEmail();
        return form;
    }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
}

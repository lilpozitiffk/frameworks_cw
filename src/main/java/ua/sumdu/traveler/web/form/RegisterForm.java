package ua.sumdu.traveler.web.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class RegisterForm {
    @NotBlank(message = "Вкажіть логін")
    @Size(min = 3, max = 50, message = "Логін від 3 до 50 символів")
    @Pattern(regexp = "[A-Za-z0-9_.-]*", message = "Логін: латинські літери, цифри, крапка, дефіс, підкреслення")
    private String username;

    @Size(min = 8, max = 72, message = "Пароль від 8 до 72 символів")
    private String password;

    private String confirmPassword;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getConfirmPassword() {
        return confirmPassword;
    }

    public void setConfirmPassword(String confirmPassword) {
        this.confirmPassword = confirmPassword;
    }
}

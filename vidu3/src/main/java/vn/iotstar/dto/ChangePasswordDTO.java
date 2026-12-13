package vn.iotstar.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ChangePasswordDTO {
    @NotBlank
    private String currentPassword;

    @NotBlank
    @Size(min = 6, max = 100, message = "Mật khẩu mới phải có từ 6 đến 100 ký tự.")
    private String newPassword;

    @NotBlank
    private String confirmPassword;
}

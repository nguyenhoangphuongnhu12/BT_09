package vn.iotstar.service;

import vn.iotstar.dto.RegisterDTO;
import vn.iotstar.dto.ResetPasswordDTO;
import vn.iotstar.dto.VerifyOtpDTO;

public interface AuthService {
    boolean register(RegisterDTO request);
    boolean verifyRegister(VerifyOtpDTO request);
    boolean resendRegisterOtp(String email);
    boolean forgotPassword(String email);
    boolean verifyResetOtp(VerifyOtpDTO request);
    void resetPassword(ResetPasswordDTO request);
}

package vn.iotstar.service;

public interface OtpService {
    void clearForEmail(String email);
    boolean createAndSend(String email, String type);
    boolean hasActiveOtp(String email, String type);
    boolean verify(String email, String type, String otp, boolean consume);
}

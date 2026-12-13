package vn.iotstar.service;

public interface EmailService {
    boolean sendOtp(String email, String otp, String type);
}

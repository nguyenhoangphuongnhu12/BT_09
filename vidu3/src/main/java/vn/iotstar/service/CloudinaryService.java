package vn.iotstar.service;

import org.springframework.web.multipart.MultipartFile;

public interface CloudinaryService {
    CloudinaryUploadResult upload(MultipartFile image);
    void delete(String publicId);

    record CloudinaryUploadResult(String url, String publicId) {}
}

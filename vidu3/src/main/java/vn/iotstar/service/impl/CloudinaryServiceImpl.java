package vn.iotstar.service.impl;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import vn.iotstar.service.CloudinaryService;

import java.io.IOException;
import java.util.Map;

@Service
public class CloudinaryServiceImpl implements CloudinaryService {
    private final Cloudinary cloudinary;

    public CloudinaryServiceImpl(Cloudinary cloudinary) {
        this.cloudinary = cloudinary;
    }

    @Override
    public CloudinaryUploadResult upload(MultipartFile image) {
        if (image == null || image.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng chọn ảnh để tải lên.");
        }
        try {
            Map<?, ?> result = cloudinary.uploader().upload(
                    image.getBytes(), ObjectUtils.asMap("folder", "shop/products", "resource_type", "image"));
            Object secureUrl = result.get("secure_url");
            Object publicId = result.get("public_id");
            if (!(secureUrl instanceof String url) || url.isBlank()
                    || !(publicId instanceof String id) || id.isBlank()) {
                throw new IllegalStateException("Cloudinary không trả về secure_url/public_id hợp lệ.");
            }
            return new CloudinaryUploadResult(url, id);
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Không thể tải ảnh lên Cloudinary: " + exception.getMessage(), exception);
        }
    }

    @Override
    public void delete(String publicId) {
        if (publicId == null || publicId.isBlank()) {
            return;
        }
        try {
            cloudinary.uploader().destroy(publicId, ObjectUtils.emptyMap());
        } catch (IOException exception) {
            throw new IllegalStateException("Không thể xóa ảnh trên Cloudinary.", exception);
        }
    }
}

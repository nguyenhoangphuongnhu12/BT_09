package vn.iotstar.service.impl;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.iotstar.dto.ProductDTO;
import vn.iotstar.entity.Product;
import vn.iotstar.entity.User;
import vn.iotstar.mapper.ProductMapper;
import vn.iotstar.repository.ProductRepository;
import vn.iotstar.repository.UserRepository;
import vn.iotstar.service.CloudinaryService;
import vn.iotstar.service.ProductService;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class ProductServiceImpl implements ProductService {
    private final ProductRepository products;
    private final UserRepository users;
    private final ProductMapper mapper;
    private final CloudinaryService cloudinary;

    public ProductServiceImpl(ProductRepository products, UserRepository users,
                              ProductMapper mapper, CloudinaryService cloudinary) {
        this.products = products;
        this.users = users;
        this.mapper = mapper;
        this.cloudinary = cloudinary;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductDTO> search(String keyword, Long userId, Pageable pageable) {
        return products.search(keyword == null || keyword.isBlank() ? null : keyword.trim(), userId, pageable)
                .map(mapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductDTO> findByUser(Long userId, Pageable pageable) {
        return products.findByUserId(userId, pageable).map(mapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ProductDTO> findById(Long id) {
        return products.findById(id).map(mapper::toDto);
    }

    @Override
    @Transactional
    public ProductDTO create(ProductDTO dto, Long userId) {
        User user = users.findById(userId).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy người dùng."));
        if (user.getRole() == null || !"ROLE_ADMIN".equals(user.getRole().getName())) {
            throw new IllegalArgumentException("Chỉ tài khoản quản trị mới có thể tạo sản phẩm.");
        }
        Product product = mapper.toEntity(dto);
        product.setUser(user);
        product.setCreatedAt(LocalDateTime.now());
        if (dto.getImage() != null && !dto.getImage().isEmpty()) {
            product.setImageUrl(imageValue(cloudinary.upload(dto.getImage())));
        }
        return mapper.toDto(products.save(product));
    }

    @Override
    @Transactional
    public ProductDTO update(Long id, ProductDTO dto, Long userId, boolean admin) {
        Product product = products.findById(id).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm."));
        if (!admin && !product.getUser().getId().equals(userId)) {
            throw new IllegalArgumentException("Bạn chỉ có thể sửa sản phẩm của mình.");
        }
        product.setName(dto.getName());
        product.setDescription(dto.getDescription());
        product.setPrice(dto.getPrice());
        if (dto.getImage() != null && !dto.getImage().isEmpty()) {
            String oldImage = product.getImageUrl();
            product.setImageUrl(imageValue(cloudinary.upload(dto.getImage())));
            deleteStoredImage(oldImage);
        } else if (dto.isRemoveImage()) {
            deleteStoredImage(product.getImageUrl());
            product.setImageUrl(null);
        }
        return mapper.toDto(product);
    }

    @Override
    @Transactional
    public void delete(Long id, Long userId, boolean admin) {
        Product product = products.findById(id).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm."));
        if (!admin && !product.getUser().getId().equals(userId)) {
            throw new IllegalArgumentException("Bạn chỉ có thể xóa sản phẩm của mình.");
        }
        deleteStoredImage(product.getImageUrl());
        products.delete(product);
    }

    @Override
    public long countProducts() {
        return products.count();
    }

    @Override
    public long countByUser(Long userId) {
        return products.countByUserId(userId);
    }

    private String imageValue(CloudinaryService.CloudinaryUploadResult upload) {
        return upload.url();
    }

    private void deleteStoredImage(String imageValue) {
        if (imageValue == null || imageValue.isBlank()) {
            return;
        }
        int separator = imageValue.indexOf('|');
        if (separator >= 0) {
            cloudinary.delete(imageValue.substring(separator + 1));
            return;
        }

        String path = URI.create(imageValue).getPath();
        int uploadPath = path.indexOf("/upload/");
        if (uploadPath < 0) {
            return;
        }
        String assetPath = path.substring(uploadPath + "/upload/".length());
        String[] segments = assetPath.split("/");
        for (int i = 0; i < segments.length; i++) {
            if (segments[i].matches("v\\d+")) {
                assetPath = String.join("/", java.util.Arrays.copyOfRange(segments, i + 1, segments.length));
                break;
            }
        }
        int lastSlash = assetPath.lastIndexOf('/');
        int extension = assetPath.lastIndexOf('.');
        if (extension > lastSlash) {
            assetPath = assetPath.substring(0, extension);
        }
        if (!assetPath.isBlank()) {
            cloudinary.delete(assetPath);
        }
    }
}

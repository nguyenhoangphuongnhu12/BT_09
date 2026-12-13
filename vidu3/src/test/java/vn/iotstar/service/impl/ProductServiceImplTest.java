package vn.iotstar.service.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import vn.iotstar.dto.ProductDTO;
import vn.iotstar.entity.Product;
import vn.iotstar.entity.Role;
import vn.iotstar.entity.User;
import vn.iotstar.mapper.ProductMapper;
import vn.iotstar.repository.ProductRepository;
import vn.iotstar.repository.UserRepository;
import vn.iotstar.service.CloudinaryService;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ProductServiceImplTest {
    private ProductRepository products;
    private UserRepository users;
    private ProductMapper mapper;
    private CloudinaryService cloudinary;
    private ProductServiceImpl service;

    @BeforeEach
    void setUp() {
        products = mock(ProductRepository.class);
        users = mock(UserRepository.class);
        mapper = mock(ProductMapper.class);
        cloudinary = mock(CloudinaryService.class);
        service = new ProductServiceImpl(products, users, mapper, cloudinary);
    }

    @Test
    void storesCloudinarySecureUrlWithoutAppendingPublicId() {
        User owner = new User();
        owner.setId(8L);
        owner.setRole(new Role("ROLE_ADMIN"));
        ProductDTO request = new ProductDTO();
        request.setName("Camera");
        request.setPrice(new BigDecimal("19.99"));
        request.setImage(new MockMultipartFile("image", "camera.png", "image/png", new byte[]{1}));
        Product product = new Product();
        when(users.findById(8L)).thenReturn(Optional.of(owner));
        when(mapper.toEntity(request)).thenReturn(product);
        when(cloudinary.upload(request.getImage()))
                .thenReturn(new CloudinaryService.CloudinaryUploadResult(
                        "https://cdn.example/camera.png", "shop/products/camera"));
        when(products.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(mapper.toDto(product)).thenAnswer(invocation -> {
            ProductDTO result = new ProductDTO();
            result.setImageUrl(product.getImageUrl());
            return result;
        });

        ProductDTO result = service.create(request, 8L);

        assertEquals("https://cdn.example/camera.png", result.getImageUrl());
        assertEquals(owner, product.getUser());
    }

    @Test
    void refusesToCreateProductForNonAdminUser() {
        User user = new User();
        user.setRole(new Role("ROLE_USER"));
        ProductDTO request = new ProductDTO();
        when(users.findById(8L)).thenReturn(Optional.of(user));

        org.junit.jupiter.api.Assertions.assertThrows(
                IllegalArgumentException.class, () -> service.create(request, 8L));

        verify(products, never()).save(any(Product.class));
    }

    @Test
    void deletesCloudinaryAssetUsingPublicIdFromSecureUrl() {
        User owner = new User();
        owner.setId(8L);
        Product product = new Product();
        product.setUser(owner);
        product.setImageUrl("https://res.cloudinary.com/demo/image/upload/v1234567890/shop/products/camera.jpg");
        ProductDTO update = new ProductDTO();
        update.setName("Camera");
        update.setDescription("Updated");
        update.setPrice(new BigDecimal("19.99"));
        update.setRemoveImage(true);
        when(products.findById(12L)).thenReturn(Optional.of(product));
        when(mapper.toDto(product)).thenReturn(new ProductDTO());

        service.update(12L, update, 8L, false);

        assertNull(product.getImageUrl());
        verify(cloudinary).delete("shop/products/camera");
    }

    @Test
    void replacesImageOnUpdateAndStoresNewSecureUrl() {
        Product product = new Product();
        product.setImageUrl("https://res.cloudinary.com/demo/image/upload/v1234567890/shop/products/old-camera.jpg");
        ProductDTO update = new ProductDTO();
        update.setName("Camera");
        update.setDescription("Updated");
        update.setPrice(new BigDecimal("19.99"));
        update.setImage(new MockMultipartFile("image", "new-camera.png", "image/png", new byte[]{1}));
        when(products.findById(12L)).thenReturn(Optional.of(product));
        when(cloudinary.upload(update.getImage()))
                .thenReturn(new CloudinaryService.CloudinaryUploadResult(
                        "https://res.cloudinary.com/demo/image/upload/v1234567891/shop/products/new-camera.png",
                        "shop/products/new-camera"));
        when(mapper.toDto(product)).thenReturn(new ProductDTO());

        service.update(12L, update, null, true);

        assertEquals("https://res.cloudinary.com/demo/image/upload/v1234567891/shop/products/new-camera.png",
                product.getImageUrl());
        verify(cloudinary).upload(update.getImage());
        verify(cloudinary).delete("shop/products/old-camera");
    }
}

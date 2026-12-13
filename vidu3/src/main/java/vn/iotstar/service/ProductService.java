package vn.iotstar.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import vn.iotstar.dto.ProductDTO;

import java.util.Optional;

public interface ProductService {
    Page<ProductDTO> search(String keyword, Long userId, Pageable pageable);
    Page<ProductDTO> findByUser(Long userId, Pageable pageable);
    Optional<ProductDTO> findById(Long id);
    ProductDTO create(ProductDTO product, Long userId);
    ProductDTO update(Long id, ProductDTO product, Long userId, boolean admin);
    void delete(Long id, Long userId, boolean admin);
    long countProducts();
    long countByUser(Long userId);
}

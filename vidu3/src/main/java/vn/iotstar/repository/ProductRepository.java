package vn.iotstar.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.iotstar.entity.Product;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {
    @Query(value = """
            select p from Product p join fetch p.user
            where (:userId is null or p.user.id = :userId) and
                  (:keyword is null or
                  lower(p.name) like lower(concat('%', :keyword, '%')) or
                  lower(p.description) like lower(concat('%', :keyword, '%')))
            """,
            countQuery = """
            select count(p) from Product p
            where (:userId is null or p.user.id = :userId) and
                  (:keyword is null or
                  lower(p.name) like lower(concat('%', :keyword, '%')) or
                  lower(p.description) like lower(concat('%', :keyword, '%')))
            """)
    Page<Product> search(@Param("keyword") String keyword, @Param("userId") Long userId, Pageable pageable);

    Page<Product> findByUserId(Long userId, Pageable pageable);

    List<Product> findAllByUserId(Long userId);

    long countByUserId(Long userId);
}

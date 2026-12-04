
package com.shopsphere.cart_service.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.shopsphere.cart_service.entity.CartItem;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    @Query("""
            SELECT ci
            FROM CartItem ci
            WHERE ci.cart.userEmail = :userEmail
            """)
    List<CartItem> findByUserEmail(
            @Param("userEmail") String userEmail
    );

    @Query("""
            SELECT ci
            FROM CartItem ci
            WHERE ci.id = :itemId
            AND ci.cart.userEmail = :userEmail
            """)
    Optional<CartItem> findCartItemByIdAndUserEmail(
            @Param("itemId") Long itemId,
            @Param("userEmail") String userEmail
    );

    @Query("""
            SELECT ci
            FROM CartItem ci
            WHERE ci.cart.userEmail = :userEmail
            AND ci.productId = :productId
            """)
    Optional<CartItem> findExistingProduct(
            @Param("userEmail") String userEmail,
            @Param("productId") Long productId
    );

    void deleteByCartUserEmail(String userEmail);
}

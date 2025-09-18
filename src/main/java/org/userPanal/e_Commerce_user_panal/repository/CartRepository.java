package org.userPanal.e_Commerce_user_panal.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.userPanal.e_Commerce_user_panal.model.TblCartItem;
import org.userPanal.e_Commerce_user_panal.model.TblProducts;
import org.userPanal.e_Commerce_user_panal.model.TblUser;

import java.util.List;
import java.util.Optional;

@Repository
public interface CartRepository extends JpaRepository<TblCartItem, Long> {

    List<TblCartItem> findByUser(TblUser user);

    List<TblCartItem> findByUserId(Long userId);

    void deleteByUserId(Long userId);

    Optional<TblCartItem> findByUserAndProduct(TblUser user, TblProducts productId);


    @Query("SELECT ci FROM TblCartItem ci JOIN FETCH ci.product WHERE ci.user = :user")
    List<TblCartItem> findByUserWithProduct(@Param("user") TblUser user);


}

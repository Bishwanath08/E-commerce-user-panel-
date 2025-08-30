package org.userPanal.e_Commerce_user_panal.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.userPanal.e_Commerce_user_panal.model.TblProducts;
import java.util.List;
import java.util.Optional;


@Repository
public interface ProductRepository extends JpaRepository<TblProducts, Long> {

    @Query("SELECT p FROM TblProducts p WHERE p.subCategoryId.id = :subId AND p.isDeleted = false")
    List<TblProducts> findBySubCategoryId(@Param("subId") Long subCategoryId);

    Optional<TblProducts> findById(TblProducts productId);


//    List<TblProducts> findBySubCategory_IdAndIsDeletedFalse(Long subCategoryId);
}

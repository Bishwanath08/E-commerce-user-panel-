package org.userPanal.e_Commerce_user_panal.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.userPanal.e_Commerce_user_panal.model.TblCategory;
import java.util.List;


@Repository
public interface CategoryRepository extends JpaRepository<TblCategory, Long> {

    @Query("SELECT DISTINCT c FROM TblCategory c LEFT JOIN FETCH c.subCategoryId s WHERE c.isDeleted = false AND s.isDeleted = false")
    List<TblCategory> getAllRecordNonDeleted();

}

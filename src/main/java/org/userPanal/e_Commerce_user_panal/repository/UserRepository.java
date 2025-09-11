package org.userPanal.e_Commerce_user_panal.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.userPanal.e_Commerce_user_panal.model.TblUser;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<TblUser, Long> {


    Optional<TblUser> findByUsername( String username);

    Optional<TblUser> findByEmail( String email);

    Optional<TblUser> findByMobile(String mobile);

    @Query("SELECT COUNT(u.id) FROM TblUser u WHERE u.mobile = :mobile")
    int checkExitingMobile(@Param("mobile") String mobile);
}

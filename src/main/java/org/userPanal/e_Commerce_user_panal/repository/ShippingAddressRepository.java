package org.userPanal.e_Commerce_user_panal.repository;

import lombok.extern.java.Log;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.userPanal.e_Commerce_user_panal.model.TblShippingAddress;

@Repository
public interface ShippingAddressRepository extends JpaRepository<TblShippingAddress, Long> {
}

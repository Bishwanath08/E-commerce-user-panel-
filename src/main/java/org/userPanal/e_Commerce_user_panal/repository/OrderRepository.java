package org.userPanal.e_Commerce_user_panal.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.userPanal.e_Commerce_user_panal.Enum.OrderStatus;
import org.userPanal.e_Commerce_user_panal.model.TblOrder;
import org.userPanal.e_Commerce_user_panal.model.TblUser;

import java.util.List;

@Repository
public interface  OrderRepository extends JpaRepository<TblOrder, Long> {

    List<TblOrder> findByUser(TblUser userId);

    List<TblOrder> findByUserAndOrderStatus(TblUser user, OrderStatus status);
}

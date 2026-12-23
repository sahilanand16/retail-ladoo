package com.maakehaathkeladdu.repo;

import com.maakehaathkeladdu.model.CustomerOrder;
import com.maakehaathkeladdu.model.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<CustomerOrder, Long> {
    Optional<CustomerOrder> findByOrderCode(String orderCode);

    List<CustomerOrder> findTop10ByPhoneOrderByCreatedAtDesc(String phone);

    List<CustomerOrder> findAllByOrderByCreatedAtDesc();

    long countByStatusNot(OrderStatus status);

    @Query("select coalesce(sum(o.total), 0) from CustomerOrder o")
    long sumRevenue();

    @Query("select coalesce(sum(o.total), 0) from CustomerOrder o where o.status = com.maakehaathkeladdu.model.OrderStatus.DELIVERED")
    long sumDeliveredRevenue();
}

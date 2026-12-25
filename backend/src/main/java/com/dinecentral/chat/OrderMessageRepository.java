package com.dinecentral.chat;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderMessageRepository extends JpaRepository<OrderMessage, Long> {

    List<OrderMessage> findByOrderIdOrderByIdAsc(Long orderId);

    long countByOrderId(Long orderId);
}

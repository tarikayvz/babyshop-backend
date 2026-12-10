package babyshop.service;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.entity.Order;
import babyshop.entity.OrderStatusHistory;
import babyshop.entity.User;

import babyshop.enums.OrderStatus;

import babyshop.repository.OrderStatusHistoryRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OrderStatusHistoryService {

    private final NotificationEventService notificationEventService;

    private final OrderStatusHistoryRepository
            historyRepository;

    // ==========================================
    // RECORD STATUS CHANGE
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(

            Order order,

            OrderStatus previousStatus,

            OrderStatus newStatus,

            String reason,

            User changedBy) {

        OrderStatusHistory history =
                new OrderStatusHistory();

        history.setOrder(order);

        history.setPreviousStatus(previousStatus);

        history.setNewStatus(newStatus);

        history.setReason(reason);

        history.setChangedBy(changedBy);

        historyRepository.save(history);
        if (previousStatus != newStatus && order.getStatus() == newStatus) {
            notificationEventService.orderStatusChanged(order);
        }
    }
}
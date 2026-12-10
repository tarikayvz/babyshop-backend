package babyshop.service;

import java.util.List;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.entity.ReturnHistory;
import babyshop.entity.ReturnRequest;
import babyshop.entity.User;

import babyshop.enums.ReturnHistorySource;
import babyshop.enums.ReturnStatus;

import babyshop.repository.ReturnHistoryRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReturnHistoryService {

    private final NotificationEventService notificationEventService;

    private final ReturnHistoryRepository historyRepository;
    private final CommerceMailService commerceMailService;

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(

            ReturnRequest request,
            ReturnStatus previousStatus,
            ReturnStatus newStatus,
            String description,
            ReturnHistorySource source,
            User changedBy) {

        ReturnHistory history = new ReturnHistory();

        history.setReturnRequest(request);
        history.setPreviousStatus(previousStatus);
        history.setNewStatus(newStatus);

        history.setDescription(
                normalizeDescription(description)
        );

        history.setSource(source);
        history.setChangedBy(changedBy);

        historyRepository.saveAndFlush(history);
        if (previousStatus != newStatus && request.getStatus() == newStatus) {
            notificationEventService.returnStatusChanged(request);
            commerceMailService.returnStatusChanged(request, history.getId());
        }
    }

    @Transactional(readOnly = true)
    public List<ReturnHistory> getHistory(Long returnId) {

        return historyRepository
                .findByReturnRequestIdOrderByCreatedAtAscIdAsc(
                        returnId
                );
    }

    private String normalizeDescription(String description) {

        if (description == null || description.isBlank()) {

            return null;
        }

        return description.trim();
    }
}

package babyshop.mapper;

import org.springframework.stereotype.Component;

import babyshop.dto.returns.ReturnHistoryResponse;
import babyshop.entity.ReturnHistory;

@Component
public class ReturnHistoryMapper {

    public ReturnHistoryResponse toResponse(
            ReturnHistory history) {

        return new ReturnHistoryResponse(

                history.getId(),
                history.getReturnRequest().getId(),

                history.getPreviousStatus(),
                history.getNewStatus(),

                history.getDescription(),
                history.getSource(),

                history.getCreatedAt()
        );
    }
}
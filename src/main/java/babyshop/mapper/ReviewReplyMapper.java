package babyshop.mapper;

import org.springframework.stereotype.Component;

import babyshop.dto.review.ReviewReplyResponse;
import babyshop.entity.ReviewReply;

@Component
public class ReviewReplyMapper {

    public ReviewReplyResponse toResponse(
        ReviewReply reply
    ) {

        if (reply == null || !reply.isActive()) {
            return null;
        }

        return new ReviewReplyResponse(

            reply.getId(),

            reply.getMessage(),

            reply.getCreatedAt(),

            reply.getUpdatedAt()
        );
    }
}
package babyshop.service;

import org.springframework.http.HttpStatus;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.review.ReviewReplyResponse;

import babyshop.entity.ProductReview;
import babyshop.entity.ReviewReply;
import babyshop.entity.User;

import babyshop.enums.ReviewStatus;
import babyshop.enums.ProductStatus;

import babyshop.exception.ApiException;

import babyshop.mapper.ReviewReplyMapper;

import babyshop.repository.ReviewReplyRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReviewReplyService {

    private final ReviewReplyRepository replyRepository;

    private final ReviewAccessService reviewAccessService;

    private final ReviewReplyMapper replyMapper;

    // ==========================================
    // CREATE OR UPDATE REPLY
    // ==========================================

    @Transactional
    public ReviewReplyResponse saveReply(

        Long adminId,

        Long reviewId,

        String message

    ) {

        User admin = reviewAccessService
            .requireActiveAdmin(adminId);

        ProductReview review =
            reviewAccessService.lockReview(reviewId);

        if (review.getStatus() != ReviewStatus.APPROVED) {

            throw new ApiException(
                HttpStatus.CONFLICT,
                "REVIEW_NOT_APPROVED",
                "Sadece onaylanmis yorumlara cevap verilebilir."
            );
        }

        if (
            review.getProduct().getStatus()
                != ProductStatus.ACTIVE
        ) {

            throw new ApiException(
                HttpStatus.CONFLICT,
                "PRODUCT_NOT_ACTIVE",
                "Urun aktif degil."
            );
        }

        String normalizedMessage =
            normalizeMessage(message);

        ReviewReply reply = replyRepository

            .findByReviewId(reviewId)

            .orElseGet(ReviewReply::new);

        if (
            reply.getId() != null
            && reply.isActive()
            && normalizedMessage.equals(reply.getMessage())
        ) {

            return replyMapper.toResponse(reply);
        }

        reply.setReview(review);

        reply.setAdmin(admin);

        reply.setMessage(normalizedMessage);

        reply.setActive(true);

        return replyMapper.toResponse(
            replyRepository.saveAndFlush(reply)
        );
    }

    // ==========================================
    // GET REPLY
    // ==========================================

    @Transactional(readOnly = true)
    public ReviewReplyResponse getReply(

        Long adminId,

        Long reviewId

    ) {

        reviewAccessService.requireActiveAdmin(adminId);

        ReviewReply reply = replyRepository

            .findByReviewIdAndActiveTrue(reviewId)

            .orElseThrow(() -> new ApiException(
                HttpStatus.NOT_FOUND,
                "REVIEW_REPLY_NOT_FOUND",
                "Yorum cevabi bulunamadi."
            ));

        return replyMapper.toResponse(reply);
    }

    // ==========================================
    // DELETE REPLY
    // ==========================================

    @Transactional
    public void deleteReply(

        Long adminId,

        Long reviewId

    ) {

        reviewAccessService.requireActiveAdmin(adminId);

        reviewAccessService.lockReview(reviewId);

        ReviewReply reply = replyRepository

            .findByReviewId(reviewId)

            .orElse(null);

        if (reply == null || !reply.isActive()) {

            return;
        }

        reply.setActive(false);

        replyRepository.saveAndFlush(reply);
    }

    // ==========================================
    // VALIDATION
    // ==========================================

    private String normalizeMessage(String message) {

        if (message == null || message.isBlank()) {

            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "REPLY_MESSAGE_REQUIRED",
                "Cevap mesaji bos olamaz."
            );
        }

        String normalized = message.strip();

        if (normalized.length() > 2000) {

            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_REPLY_MESSAGE",
                "Cevap en fazla 2000 karakter olabilir."
            );
        }

        return normalized;
    }
}
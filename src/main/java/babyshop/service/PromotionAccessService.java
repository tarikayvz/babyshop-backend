package babyshop.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.entity.Promotion;
import babyshop.entity.User;

import babyshop.enums.UserRole;

import babyshop.exception.ApiException;

import babyshop.repository.PromotionRepository;
import babyshop.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PromotionAccessService {

    private final PromotionRepository promotionRepository;
    private final UserRepository userRepository;

    public User requireActiveAdmin(Long adminId) {

        User user = userRepository.findById(adminId)
            .orElseThrow(() -> new ApiException(
                HttpStatus.UNAUTHORIZED,
                "USER_NOT_FOUND",
                "Kullanici bulunamadi."
            ));

        if (!user.isActive() || user.getRole() != UserRole.ADMIN) {
            throw new ApiException(
                HttpStatus.FORBIDDEN,
                "ADMIN_ACCESS_DENIED",
                "Admin yetkisi gerekli."
            );
        }

        return user;
    }

    public Promotion requirePromotion(Long promotionId) {

        return promotionRepository.findById(promotionId)
            .orElseThrow(() -> new ApiException(
                HttpStatus.NOT_FOUND,
                "PROMOTION_NOT_FOUND",
                "Kampanya bulunamadi."
            ));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Promotion lockPromotion(Long promotionId) {

        return promotionRepository.findByIdForUpdate(promotionId)
            .orElseThrow(() -> new ApiException(
                HttpStatus.NOT_FOUND,
                "PROMOTION_NOT_FOUND",
                "Kampanya bulunamadi."
            ));
    }
}
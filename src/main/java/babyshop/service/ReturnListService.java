package babyshop.service;

import java.util.List;
import java.util.Map;

import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.common.PageResponse;
import babyshop.dto.returns.ReturnSummaryResponse;

import babyshop.entity.ReturnRequest;
import babyshop.entity.ReturnItem;
import babyshop.entity.User;

import babyshop.enums.ReturnStatus;
import babyshop.enums.ReturnType;
import babyshop.enums.UserRole;

import babyshop.exception.ApiException;

import babyshop.mapper.ReturnMapper;

import babyshop.repository.ReturnRequestRepository;
import babyshop.repository.ReturnItemRepository;
import babyshop.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReturnListService {

    private final ReturnRequestRepository returnRepository;

    private final ReturnItemRepository itemRepository;

    private final UserRepository userRepository;

    private final ReturnMapper returnMapper;

    // ==========================================
    // CUSTOMER RETURNS
    // ==========================================

    @Transactional(readOnly = true)
    public PageResponse<ReturnSummaryResponse>
            getCustomerReturns(

                    Long userId,
                    ReturnStatus status,
                    int page,
                    int size) {

        validateActiveUser(
                userId,
                UserRole.CUSTOMER
        );

        Pageable pageable = createPageable(
                page,
                size
        );

        Page<ReturnRequest> requests;

        if (status == null) {

            requests = returnRepository.findByUserId(

                    userId,
                    pageable
            );

        } else {

            requests =
                    returnRepository.findByUserIdAndStatus(

                            userId,
                            status,
                            pageable
                    );
        }

        return mapPage(requests);
    }

    // ==========================================
    // ADMIN RETURNS
    // ==========================================

    @Transactional(readOnly = true)
    public PageResponse<ReturnSummaryResponse>
            getAdminReturns(

                    Long adminId,
                    ReturnStatus status,
                    ReturnType returnType,
                    int page,
                    int size) {

        validateActiveUser(
                adminId,
                UserRole.ADMIN
        );

        Pageable pageable = createPageable(
                page,
                size
        );

        Page<ReturnRequest> requests;

        if (status != null && returnType != null) {

            requests =
                    returnRepository.findByStatusAndReturnType(

                            status,
                            returnType,
                            pageable
                    );

        } else if (status != null) {

            requests = returnRepository.findByStatus(

                    status,
                    pageable
            );

        } else if (returnType != null) {

            requests = returnRepository.findByReturnType(

                    returnType,
                    pageable
            );

        } else {

            requests = returnRepository.findAll(
                    pageable
            );
        }

        return mapPage(requests);
    }

    // ==========================================
    // BATCH MAPPING
    // ==========================================

    private PageResponse<ReturnSummaryResponse> mapPage(
            Page<ReturnRequest> requests) {

        List<Long> returnIds = requests

                .getContent()

                .stream()

                .map(ReturnRequest::getId)

                .toList();

        Map<Long, List<ReturnItem>> groupedItems;

        if (returnIds.isEmpty()) {

            groupedItems = Map.of();

        } else {

            groupedItems = itemRepository

                    .findByReturnRequestIdInOrderByIdAsc(
                            returnIds
                    )

                    .stream()

                    .collect(Collectors.groupingBy(

                            item -> item
                                    .getReturnRequest()
                                    .getId()
                    ));
        }

        Page<ReturnSummaryResponse> response =
                requests.map(request ->

                        returnMapper.toSummaryResponse(

                                request,

                                groupedItems.getOrDefault(

                                        request.getId(),

                                        List.of()
                                )
                        )
                );

        return PageResponse.from(response);
    }

    // ==========================================
    // HELPERS
    // ==========================================

    private Pageable createPageable(

            int page,
            int size) {

        if (page < 0 || size < 1 || size > 100) {

            throw new ApiException(

                    HttpStatus.BAD_REQUEST,

                    "INVALID_PAGINATION",

                    "Gecersiz sayfalama degerleri"
            );
        }

        return PageRequest.of(

                page,

                size,

                Sort.by(

                        Sort.Direction.DESC,

                        "createdAt",
                        "id"
                )
        );
    }

    private void validateActiveUser(

            Long userId,
            UserRole role) {

        User user = userRepository

                .findById(userId)

                .orElseThrow(() -> new ApiException(

                        HttpStatus.UNAUTHORIZED,
                        "USER_NOT_FOUND",
                        "Kullanici bulunamadi"
                ));

        if (!user.isActive()
                || user.getRole() != role) {

            throw new ApiException(

                    HttpStatus.FORBIDDEN,

                    "RETURN_ACCESS_DENIED",

                    "Iade erisimi reddedildi"
            );
        }
    }
}
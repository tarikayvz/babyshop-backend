package babyshop.dto.returns;

import java.util.List;

public record AdminReturnResponse(

        ReturnResponse returnRequest,

        Long userId,
        String customerEmail,

        String adminNote,

        Long reviewedById,

        boolean reviewable,

        List<AdminReturnItemResponse> items

) {
}
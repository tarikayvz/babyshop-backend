package babyshop.dto.returns;

public record AdminReturnItemResponse(

        ReturnItemResponse item,

        String inspectionNote

) {
}
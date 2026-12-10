package babyshop.dto.image;

public record StoredFile(

    String fileName,
    String imageUrl,
    String contentType,
    long fileSize

) {}
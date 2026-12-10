package babyshop.service;

import java.awt.image.BufferedImage;

import java.io.IOException;

import java.nio.file.Files;
import java.nio.file.Path;

import java.util.Iterator;
import java.util.UUID;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import org.springframework.beans.factory.annotation.Value;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;

import org.springframework.http.HttpStatus;

import org.springframework.stereotype.Service;

import org.springframework.web.multipart.MultipartFile;

import babyshop.dto.image.StoredFile;
import babyshop.exception.ApiException;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class FileStorageService {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final long MAX_FILE_SIZE =
            5L * 1024 * 1024;

    private static final long MAX_PIXELS =
            20_000_000L;

    private static final String PRODUCT_URL_PREFIX =
            "/uploads/products/";

    private static final String REVIEW_URL_PREFIX =
            "/api/review-images/";

    private static final Pattern FILE_NAME_PATTERN =
            Pattern.compile(
                "^[a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-"
                + "[a-f0-9]{4}-[a-f0-9]{12}\\.(jpg|png)$"
            );

    // ==========================================
    // DIRECTORIES
    // ==========================================

    private final Path uploadDirectory;

    private final Path reviewUploadDirectory;

    public FileStorageService(

        @Value("${app.storage.upload-dir}")
        String uploadDir,

        @Value("${app.storage.review-upload-dir:uploads/reviews}")
        String reviewUploadDir

    ) {

        this.uploadDirectory = Path.of(uploadDir)
            .toAbsolutePath()
            .normalize();

        this.reviewUploadDirectory =
            Path.of(reviewUploadDir)
                .toAbsolutePath()
                .normalize();

        try {

            Files.createDirectories(uploadDirectory);

            Files.createDirectories(reviewUploadDirectory);

            Path productRealPath =
                uploadDirectory.toRealPath();

            Path reviewRealPath =
                reviewUploadDirectory.toRealPath();

            if (
                reviewRealPath.startsWith(productRealPath)
                || productRealPath.startsWith(reviewRealPath)
            ) {

                throw new IllegalStateException(
                    "Urun ve yorum depolama klasorleri "
                    + "birbirinden bagimsiz olmalidir."
                );
            }

        } catch (IOException e) {

            throw new IllegalStateException(
                "Dosya yukleme klasorleri olusturulamadi.",
                e
            );
        }
    }

    // ==========================================
    // STORE PRODUCT IMAGE
    // ==========================================

    public StoredFile store(MultipartFile file) {

        return storeImage(
            file,
            uploadDirectory,
            PRODUCT_URL_PREFIX
        );
    }

    // ==========================================
    // STORE REVIEW IMAGE
    // ==========================================

    public StoredFile storeReviewImage(
        MultipartFile file
    ) {

        return storeImage(
            file,
            reviewUploadDirectory,
            REVIEW_URL_PREFIX
        );
    }

    // ==========================================
    // SHARED IMAGE STORAGE
    // ==========================================

    private StoredFile storeImage(

        MultipartFile file,

        Path directory,

        String urlPrefix

    ) {

        if (file == null || file.isEmpty()) {

            throw invalidImage(
                "Dosya bos olamaz."
            );
        }

        if (file.getSize() > MAX_FILE_SIZE) {

            throw new ApiException(
                HttpStatus.PAYLOAD_TOO_LARGE,
                "FILE_TOO_LARGE",
                "Dosya boyutu en fazla 5 MB olabilir."
            );
        }

        Path target = null;

        try (

            var input = file.getInputStream();

            ImageInputStream imageInput =
                ImageIO.createImageInputStream(input)

        ) {

            if (imageInput == null) {

                throw invalidImage(
                    "Gecersiz gorsel dosyasi."
                );
            }

            Iterator<ImageReader> readers =
                ImageIO.getImageReaders(imageInput);

            if (!readers.hasNext()) {

                throw invalidImage(
                    "Gecersiz gorsel dosyasi."
                );
            }

            ImageReader reader = readers.next();

            try {

                reader.setInput(
                    imageInput,
                    true,
                    true
                );

                String format =
                    reader.getFormatName();

                String extension;

                String contentType;

                if (
                    "JPEG".equalsIgnoreCase(format)
                    || "JPG".equalsIgnoreCase(format)
                ) {

                    extension = "jpg";

                    contentType = "image/jpeg";

                } else if (
                    "PNG".equalsIgnoreCase(format)
                ) {

                    extension = "png";

                    contentType = "image/png";

                } else {

                    throw invalidImage(
                        "Sadece JPEG ve PNG desteklenir."
                    );
                }

                int width = reader.getWidth(0);

                int height = reader.getHeight(0);

                if (
                    width <= 0
                    || height <= 0
                    || (long) width * height > MAX_PIXELS
                ) {

                    throw invalidImage(
                        "Gorsel cozunurlugu cok yuksek."
                    );
                }

                BufferedImage image = reader.read(0);

                if (image == null) {

                    throw invalidImage(
                        "Gorsel okunamadi."
                    );
                }

                try {

                    String fileName =
                        UUID.randomUUID()
                        + "." + extension;

                    target = resolvePath(
                        directory,
                        fileName
                    );

                    boolean written = ImageIO.write(
                        image,
                        extension,
                        target.toFile()
                    );

                    if (!written) {

                        throw new IOException(
                            "Gorsel kaydedilemedi."
                        );
                    }

                    long storedSize = Files.size(target);

                    if (storedSize > MAX_FILE_SIZE) {

                        throw new ApiException(
                            HttpStatus.PAYLOAD_TOO_LARGE,
                            "FILE_TOO_LARGE",
                            "Islenen gorsel 5 MB sinirini asiyor."
                        );
                    }

                    return new StoredFile(
                        fileName,
                        urlPrefix + fileName,
                        contentType,
                        storedSize
                    );

                } finally {

                    image.flush();
                }

            } finally {

                reader.dispose();
            }

        } catch (ApiException e) {

            cleanup(target);

            throw e;

        } catch (javax.imageio.IIOException e) {

            cleanup(target);

            log.warn("Gorsel isleme hatasi.", e);

            throw invalidImage(
                "Gorsel okunamadi veya islenemedi."
            );

        } catch (IOException e) {

            cleanup(target);

            log.error(
                "Gorsel kaydedilemedi.",
                e
            );

            throw new ApiException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "FILE_STORAGE_ERROR",
                "Gorsel kaydedilemedi."
            );

        } catch (RuntimeException e) {

            cleanup(target);

            throw e;
        }
    }

    // ==========================================
    // LOAD REVIEW IMAGE
    // ==========================================

    public Resource loadReviewImage(
        String fileName
    ) {

        Path path = resolvePath(
            reviewUploadDirectory,
            fileName
        );

        try {

            if (
                Files.isSymbolicLink(path)
                || !Files.isRegularFile(path)
                || !Files.isReadable(path)
            ) {

                throw imageNotFound();
            }

            Resource resource =
                new UrlResource(path.toUri());

            if (!resource.exists()) {

                throw imageNotFound();
            }

            return resource;

        } catch (IOException e) {

            log.warn(
                "Yorum fotografi okunamadi: {}",
                fileName,
                e
            );

            throw imageNotFound();
        }
    }

    // ==========================================
    // DELETE PRODUCT IMAGE
    // ==========================================

    public void deleteQuietly(String fileName) {

        cleanup(
            resolvePath(
                uploadDirectory,
                fileName
            )
        );
    }

    // ==========================================
    // DELETE REVIEW IMAGE
    // ==========================================

    public void deleteReviewImageQuietly(
        String fileName
    ) {

        cleanup(
            resolvePath(
                reviewUploadDirectory,
                fileName
            )
        );
    }

    // ==========================================
    // EXTRACT REVIEW FILE NAME
    // ==========================================

    public String extractReviewFileName(
        String imageUrl
    ) {

        if (
            imageUrl == null
            || !imageUrl.startsWith(REVIEW_URL_PREFIX)
        ) {

            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_IMAGE_URL",
                "Gecersiz yorum fotografi adresi."
            );
        }

        String fileName = imageUrl.substring(
            REVIEW_URL_PREFIX.length()
        );

        validateFileName(fileName);

        return fileName;
    }

    // ==========================================
    // CONTENT TYPE
    // ==========================================

    public String getImageContentType(
        String fileName
    ) {

        validateFileName(fileName);

        if (fileName.endsWith(".png")) {

            return "image/png";
        }

        return "image/jpeg";
    }

    // ==========================================
    // RESOLVE PATH
    // ==========================================

    private Path resolvePath(

        Path directory,

        String fileName

    ) {

        validateFileName(fileName);

        Path path = directory
            .resolve(fileName)
            .normalize();

        if (!directory.equals(path.getParent())) {

            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_FILE_PATH",
                "Gecersiz dosya yolu."
            );
        }

        return path;
    }

    // ==========================================
    // VALIDATE FILE NAME
    // ==========================================

    private void validateFileName(
        String fileName
    ) {

        if (
            fileName == null
            || !FILE_NAME_PATTERN
                .matcher(fileName)
                .matches()
        ) {

            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_FILE_NAME",
                "Gecersiz dosya adi."
            );
        }
    }

    // ==========================================
    // CLEANUP
    // ==========================================

    private void cleanup(Path path) {

        if (path == null) {

            return;
        }

        try {

            Files.deleteIfExists(path);

        } catch (IOException e) {

            log.warn(
                "Dosya silinemedi: {}",
                path,
                e
            );
        }
    }

    // ==========================================
    // EXCEPTIONS
    // ==========================================

    private ApiException invalidImage(
        String message
    ) {

        return new ApiException(
            HttpStatus.BAD_REQUEST,
            "INVALID_IMAGE",
            message
        );
    }

    private ApiException imageNotFound() {

        return new ApiException(
            HttpStatus.NOT_FOUND,
            "IMAGE_NOT_FOUND",
            "Gorsel bulunamadi."
        );
    }
}
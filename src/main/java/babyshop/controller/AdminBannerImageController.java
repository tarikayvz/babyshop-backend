package babyshop.controller;

import babyshop.dto.image.StoredFile;
import babyshop.service.FileStorageService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.MediaType;

@RestController
@RequestMapping("/api/admin/site/banners/images")
public class AdminBannerImageController {
    private final FileStorageService storage;
    public AdminBannerImageController(FileStorageService storage) { this.storage = storage; }
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public StoredFile upload(@RequestParam("file") MultipartFile file) {
        return storage.store(file);
    }
}

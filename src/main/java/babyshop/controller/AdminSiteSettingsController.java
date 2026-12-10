package babyshop.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/site/settings")
public class AdminSiteSettingsController {
    private final JdbcTemplate jdbc;
    public AdminSiteSettingsController(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public record SettingsRequest(
        @NotBlank @Size(max=120) String siteName,
        @Size(max=250) String slogan,
        @Size(max=500) @Pattern(regexp="https://[^\\s]+|/uploads/[^\\s]+") String logoUrl,
        @Email @Size(max=254) String contactEmail,
        @Size(max=40) String contactPhone,
        @Size(max=160) String seoTitle,
        @Size(max=320) String seoDescription,
        @NotNull Boolean maintenanceMode,
        @Size(max=500) @Pattern(regexp="https://[^\\s]+|/uploads/[^\\s]+") String faviconUrl,
        @Size(max=40) @Pattern(regexp="[+0-9 ()-]*") String whatsappPhone,
        @Size(max=500) String storeAddress,
        @Size(max=250) String announcementText,
        Boolean announcementEnabled,
        @Pattern(regexp="#[0-9a-fA-F]{6}") String announcementBackground,
        @Pattern(regexp="#[0-9a-fA-F]{6}") String announcementColor) {}

    @GetMapping
    public Map<String,Object> get() {
        return jdbc.queryForMap("""
            SELECT site_name AS "siteName", slogan, logo_url AS "logoUrl",
            contact_email AS "contactEmail", contact_phone AS "contactPhone",
            seo_title AS "seoTitle", seo_description AS "seoDescription",
            maintenance_mode AS "maintenanceMode", favicon_url AS "faviconUrl", whatsapp_phone AS "whatsappPhone", store_address AS "storeAddress", announcement_text AS "announcementText", announcement_enabled AS "announcementEnabled", announcement_background AS "announcementBackground", announcement_color AS "announcementColor", updated_at AS "updatedAt"
            FROM site_settings WHERE id=1
            """);
    }

    @PutMapping
    @Transactional
    public Map<String,Object> update(@Valid @RequestBody SettingsRequest r) {
        jdbc.update("""
            UPDATE site_settings SET site_name=?, slogan=?, logo_url=?,
            contact_email=?, contact_phone=?, seo_title=?, seo_description=?,
            maintenance_mode=?, favicon_url=?, whatsapp_phone=?, store_address=?, announcement_text=?, announcement_enabled=COALESCE(?,announcement_enabled), announcement_background=COALESCE(?,announcement_background), announcement_color=COALESCE(?,announcement_color), updated_at=NOW() WHERE id=1
            """, r.siteName().trim(), r.slogan(), r.logoUrl(), r.contactEmail(),
            r.contactPhone(), r.seoTitle(), r.seoDescription(), r.maintenanceMode(), r.faviconUrl(), r.whatsappPhone(), r.storeAddress(), r.announcementText(), r.announcementEnabled(), r.announcementBackground(), r.announcementColor());
        return get();
    }
}

package babyshop.controller;

import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import babyshop.exception.ApiException;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api/site")
public class PublicSiteController {
    private final JdbcTemplate jdbc;
    private final babyshop.service.PublicSiteCache cache;
    public PublicSiteController(JdbcTemplate jdbc, babyshop.service.PublicSiteCache cache) { this.jdbc = jdbc; this.cache = cache; }

    @GetMapping("/settings")
    public Map<String,Object> settings() {
        return settingsFromDatabase();
    }
    private Map<String,Object> settingsFromDatabase() {
        return jdbc.queryForMap("""
            SELECT site_name AS "siteName", slogan, logo_url AS "logoUrl",
            contact_email AS "contactEmail", contact_phone AS "contactPhone",
            seo_title AS "seoTitle", seo_description AS "seoDescription",
            maintenance_mode AS "maintenanceMode", favicon_url AS "faviconUrl", whatsapp_phone AS "whatsappPhone", store_address AS "storeAddress", announcement_text AS "announcementText", announcement_enabled AS "announcementEnabled", announcement_background AS "announcementBackground", announcement_color AS "announcementColor" FROM site_settings WHERE id=1
            """);
    }
    @GetMapping("/banners")
    public List<Map<String,Object>> banners() {
        return cache.get("banners", new tools.jackson.core.type.TypeReference<List<Map<String,Object>>>() {}, this::bannersFromDatabase);
    }
    private List<Map<String,Object>> bannersFromDatabase() {
        return jdbc.queryForList("""
            SELECT id,title,description,image_url AS "imageUrl",mobile_image_url AS "mobileImageUrl",
            button_text AS "buttonText",target_url AS "targetUrl",sort_order AS "sortOrder"
            FROM site_banners WHERE active AND (starts_at IS NULL OR starts_at <= NOW())
            AND (ends_at IS NULL OR ends_at > NOW()) ORDER BY sort_order,id
            """);
    }
    @GetMapping("/pages")
    public List<Map<String,Object>> pages() {
        return cache.get("pages", new tools.jackson.core.type.TypeReference<List<Map<String,Object>>>() {}, this::pagesFromDatabase);
    }
    private List<Map<String,Object>> pagesFromDatabase() {
        return jdbc.queryForList("SELECT id,slug,title,show_in_footer AS \"showInFooter\",sort_order AS \"sortOrder\" FROM site_pages WHERE active ORDER BY sort_order,id");
    }
    @GetMapping("/pages/{slug}")
    public Map<String,Object> page(@PathVariable String slug) {
        var rows = jdbc.queryForList("SELECT id,slug,title,content,rich_text AS \"richText\",seo_title AS \"seoTitle\",seo_description AS \"seoDescription\" FROM site_pages WHERE active AND slug=?",slug);
        if(rows.isEmpty()) throw new ApiException(HttpStatus.NOT_FOUND,"SITE_PAGE_NOT_FOUND","Sayfa bulunamadi");
        var result=rows.get(0);
        if(Boolean.TRUE.equals(result.get("richText"))) result.put("content",babyshop.service.SiteHtml.clean((String)result.get("content")));
        return result;
    }
    @GetMapping("/faqs")
    public List<Map<String,Object>> faqs() {
        return cache.get("faqs", new tools.jackson.core.type.TypeReference<List<Map<String,Object>>>() {}, this::faqsFromDatabase);
    }
    private List<Map<String,Object>> faqsFromDatabase() {
        return jdbc.queryForList("SELECT id,question,answer,sort_order AS \"sortOrder\" FROM site_faqs WHERE active ORDER BY sort_order,id");
    }
    @GetMapping("/social-links")
    public List<Map<String,Object>> socialLinks() {
        return cache.get("socialLinks", new tools.jackson.core.type.TypeReference<List<Map<String,Object>>>() {}, this::socialLinksFromDatabase);
    }
    private List<Map<String,Object>> socialLinksFromDatabase() {
        return jdbc.queryForList("SELECT id,platform,url,sort_order AS \"sortOrder\" FROM site_social_links WHERE active ORDER BY sort_order,id");
    }
}

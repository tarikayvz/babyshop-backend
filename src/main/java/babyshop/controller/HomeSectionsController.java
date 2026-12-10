package babyshop.controller;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import babyshop.exception.ApiException;
import babyshop.service.PublicSiteCache;
import tools.jackson.core.type.TypeReference;

@RestController
public class HomeSectionsController {
    private final JdbcTemplate jdbc;
    private static final List<String> KEYS = List.of("hero","perks","categories","giftShowcase","featured","newest","discounted","extras");
    private final PublicSiteCache cache;
    public HomeSectionsController(JdbcTemplate jdbc, PublicSiteCache cache) { this.jdbc = jdbc; this.cache = cache; }
    public record Section(String key, Boolean visible) {}
    @GetMapping("/api/site/home-sections")
    public List<Section> getPublic() {
        return cache.get("home-sections", new TypeReference<List<Section>>() {}, this::get);
    }
    @GetMapping("/api/admin/site/home-sections")
    public List<Section> getAdmin() { return get(); }
    private List<Section> get() {
        return jdbc.query("SELECT section_key, visible FROM home_sections ORDER BY sort_order, section_key",
            (rs,n) -> new Section(rs.getString(1),rs.getBoolean(2)));
    }
    @PutMapping("/api/admin/site/home-sections")
    @Transactional
    public List<Section> update(@RequestBody List<Section> rows) {
        if (rows == null || rows.size() != KEYS.size() ||
            rows.stream().anyMatch(r -> r == null || r.key() == null || !KEYS.contains(r.key()) || r.visible() == null) ||
            rows.stream().map(Section::key).distinct().count() != KEYS.size())
            throw new ApiException(HttpStatus.BAD_REQUEST,"INVALID_HOME_SECTIONS","Gecersiz ana sayfa bolumleri");
        jdbc.queryForList("SELECT section_key FROM home_sections ORDER BY section_key FOR UPDATE");
        for (int i=0;i<rows.size();i++) {
            Section r=rows.get(i);
            jdbc.update("UPDATE home_sections SET sort_order=?, visible=? WHERE section_key=?",i,r.visible(),r.key());
        }
        cache.evictAfterCommit("home-sections");
        return get();
    }
}

package babyshop.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/site/banners")
public class AdminSiteBannerController {
    private final JdbcTemplate jdbc;
    public AdminSiteBannerController(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    private static final String SELECT = """
        SELECT id,title,description,image_url AS "imageUrl",mobile_image_url AS "mobileImageUrl",
        button_text AS "buttonText",target_url AS "targetUrl",sort_order AS "sortOrder",active,
        starts_at AS "startsAt",ends_at AS "endsAt",created_at AS "createdAt",updated_at AS "updatedAt"
        FROM site_banners
        """;
    public record BannerRequest(
        @NotBlank @Size(max=150) String title,
        @Size(max=500) String description,
        @NotBlank @Size(max=500) @Pattern(regexp="https://[^\\s\\\\]+|/uploads/[^\\s\\\\]+") String imageUrl,
        @Size(max=500) @Pattern(regexp="https://[^\\s\\\\]+|/uploads/[^\\s\\\\]+") String mobileImageUrl,
        @Size(max=80) String buttonText,
        @Size(max=500) @Pattern(regexp="/(?!/)[^\\s\\\\]*") String targetUrl,
        @NotNull @Min(0) Integer sortOrder,
        @NotNull Boolean active,
        OffsetDateTime startsAt, OffsetDateTime endsAt) {}
    private void validate(BannerRequest r) {
        if (r.startsAt()!=null && r.endsAt()!=null && !r.endsAt().isAfter(r.startsAt()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid banner dates");
        if ((r.buttonText()==null)!=(r.targetUrl()==null) || (r.buttonText()!=null && r.buttonText().isBlank()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Button text and target required together");
    }
    @GetMapping
    public List<Map<String,Object>> list() { return jdbc.queryForList(SELECT+" ORDER BY sort_order,id"); }
    @GetMapping("/{id}")
    public Map<String,Object> get(@PathVariable long id) {
        var rows=jdbc.queryForList(SELECT+" WHERE id=?",id);
        if(rows.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Banner not found");
        return rows.get(0);
    }
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Map<String,Object> create(@Valid @RequestBody BannerRequest r) {
        validate(r);
        Long id=jdbc.queryForObject("""
            INSERT INTO site_banners(title,description,image_url,mobile_image_url,button_text,target_url,sort_order,active,starts_at,ends_at)
            VALUES (?,?,?,?,?,?,?,?,?,?) RETURNING id
            """,Long.class,r.title().trim(),r.description(),r.imageUrl(),r.mobileImageUrl(),r.buttonText(),r.targetUrl(),r.sortOrder(),r.active(),r.startsAt(),r.endsAt());
        return get(id);
    }
    @PutMapping("/{id}")
    @Transactional
    public Map<String,Object> update(@PathVariable long id,@Valid @RequestBody BannerRequest r) {
        validate(r);
        requireUpdated(jdbc.update("""
            UPDATE site_banners SET title=?,description=?,image_url=?,mobile_image_url=?,button_text=?,target_url=?,sort_order=?,active=?,starts_at=?,ends_at=?,updated_at=NOW() WHERE id=?
            """,r.title().trim(),r.description(),r.imageUrl(),r.mobileImageUrl(),r.buttonText(),r.targetUrl(),r.sortOrder(),r.active(),r.startsAt(),r.endsAt(),id));
        return get(id);
    }
    @PatchMapping("/{id}/activate")
    @Transactional
    public Map<String,Object> activate(@PathVariable long id) { return setActive(id,true); }
    @PatchMapping("/{id}/deactivate")
    @Transactional
    public Map<String,Object> deactivate(@PathVariable long id) { return setActive(id,false); }
    private Map<String,Object> setActive(long id,boolean active) {
        requireUpdated(jdbc.update("UPDATE site_banners SET active=?,updated_at=NOW() WHERE id=?",active,id));
        return get(id);
    }
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) { requireUpdated(jdbc.update("DELETE FROM site_banners WHERE id=?",id)); }
    private void requireUpdated(int count) { if(count==0) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Banner not found"); }
}

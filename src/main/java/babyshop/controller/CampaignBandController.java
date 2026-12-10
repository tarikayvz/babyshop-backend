package babyshop.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.OffsetDateTime;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@RestController
public class CampaignBandController {
    private final JdbcTemplate jdbc;
    public CampaignBandController(JdbcTemplate jdbc) { this.jdbc=jdbc; }
    public record Draft(
        @Size(max=150) String headline, @Size(max=100) String eyebrow,
        @Size(max=250) String description,
        @Size(max=500) @Pattern(regexp="https://[^\\s]+|/uploads/[^\\s]+") String leftImage,
        @Size(max=500) @Pattern(regexp="https://[^\\s]+|/uploads/[^\\s]+") String rightImage,
        @Size(max=80) String buttonText,
        @Size(max=500) @Pattern(regexp="/(?!/)[^\\s\\\\]*") String targetUrl,
        @NotNull @Min(60) @Max(240) Integer height,
        @NotNull @Pattern(regexp="none|pulse|blink|slide") String animation,
        @NotNull Boolean animateImages, @NotNull Boolean mobile, @NotNull Boolean enabled,
        @NotNull @Pattern(regexp="#[0-9a-fA-F]{6}") String background,
        @NotNull @Pattern(regexp="#[0-9a-fA-F]{6}") String color,
        OffsetDateTime startsAt, OffsetDateTime endsAt) {}
    @GetMapping("/api/admin/site/campaign-band")
    public Map<String,Object> get() {
        return jdbc.queryForMap("""
          SELECT headline, eyebrow, description, left_image AS "leftImage", right_image AS "rightImage",
          button_text AS "buttonText", target_url AS "targetUrl", height, animation,
          animate_images AS "animateImages", mobile, enabled, background, color,
          starts_at AS "startsAt", ends_at AS "endsAt",
          (enabled AND (starts_at IS NULL OR starts_at <= NOW()) AND (ends_at IS NULL OR ends_at > NOW())) AS "live"
          FROM site_campaign_band WHERE id=1
          """);
    }
    @GetMapping("/api/site/campaign-band")
    public Map<String,Object> publicBand() { var band=get(); return Boolean.TRUE.equals(band.get("live")) ? band : Map.of("live",false); }
    @PutMapping("/api/admin/site/campaign-band")
    public Map<String,Object> save(@Valid @RequestBody Draft r) {
        if ((r.enabled() && (r.headline()==null || r.headline().isBlank()))
            || (r.startsAt()!=null && r.endsAt()!=null && !r.endsAt().isAfter(r.startsAt()))
            || ((r.buttonText()==null || r.buttonText().isBlank()) != (r.targetUrl()==null || r.targetUrl().isBlank())))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Kampanya alanlarini kontrol edin");
        jdbc.update("""
          UPDATE site_campaign_band SET headline=?, eyebrow=?, description=?, left_image=?, right_image=?,
          button_text=?, target_url=?, height=?, animation=?, animate_images=?, mobile=?, enabled=?,
          background=?, color=?, starts_at=?, ends_at=? WHERE id=1
          """,r.headline(),r.eyebrow(),r.description(),r.leftImage(),r.rightImage(),r.buttonText(),r.targetUrl(),
          r.height(),r.animation(),r.animateImages(),r.mobile(),r.enabled(),r.background(),r.color(),r.startsAt(),r.endsAt());
        return get();
    }
}

package babyshop.controller;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import babyshop.exception.ApiException;
import babyshop.service.PublicSiteCache;
import java.util.*;
@RestController
@RequestMapping("/api/admin/site")
public class AdminSiteContentController {
 private final JdbcTemplate jdbc;
 private final PublicSiteCache cache;
 public AdminSiteContentController(JdbcTemplate jdbc, PublicSiteCache cache){this.jdbc=jdbc;this.cache=cache;}
 private Map<String,Object> get(String table,long id){
  var rows=jdbc.queryForList("SELECT id,"+fields(table)+",sort_order AS \"sortOrder\",active FROM "+table+" WHERE id=?",id);
  if(rows.isEmpty()) throw new ApiException(HttpStatus.NOT_FOUND,"CONTENT_NOT_FOUND","Content not found");
  return safeRow(rows.get(0));
 }
 private String fields(String table){return switch(table){case "site_pages" -> "slug,title,content,seo_title AS \"seoTitle\",seo_description AS \"seoDescription\",show_in_footer AS \"showInFooter\",rich_text AS \"richText\"";case "site_faqs" -> "question,answer";case "site_social_links" -> "platform,url";default -> throw new IllegalArgumentException();};}
 private void require(int count){if(count==0) throw new ApiException(HttpStatus.NOT_FOUND,"CONTENT_NOT_FOUND","Content not found");}
 public record PageRequest(@NotBlank @Size(max=120) @Pattern(regexp="[a-z0-9]+(?:-[a-z0-9]+)*") String slug, @NotBlank @Size(max=150) String title, @NotBlank @Size(max=50000) String content, @NotNull @Min(0) Integer sortOrder,@NotNull Boolean active, @Size(max=160) String seoTitle, @Size(max=320) String seoDescription, Boolean showInFooter, Boolean richText) {}
 private Map<String,Object> safeRow(Map<String,Object> row){if(Boolean.TRUE.equals(row.get("richText"))) row.put("content",babyshop.service.SiteHtml.clean((String)row.get("content")));return row;}
 private String clean(PageRequest r){return Boolean.TRUE.equals(r.richText()) ? babyshop.service.SiteHtml.clean(r.content()) : r.content();}
 @GetMapping("/pages") public List<Map<String,Object>> listPage(){return jdbc.queryForList("SELECT id,"+fields("site_pages")+",sort_order AS \"sortOrder\",active FROM site_pages ORDER BY sort_order,id").stream().map(this::safeRow).toList();}
 @GetMapping("/pages/{id}") public Map<String,Object> getPage(@PathVariable long id){return get("site_pages",id);}
 @PostMapping("/pages") @ResponseStatus(HttpStatus.CREATED) @Transactional public Map<String,Object> createPage(@Valid @RequestBody PageRequest r){Long id=jdbc.queryForObject("INSERT INTO site_pages(slug,title,content,sort_order,active,seo_title,seo_description,show_in_footer,rich_text) VALUES (?,?,?,?,?,?,?,?,?) RETURNING id",Long.class,r.slug(),r.title(),clean(r),r.sortOrder(),r.active(),r.seoTitle(),r.seoDescription(),!Boolean.FALSE.equals(r.showInFooter()),Boolean.TRUE.equals(r.richText()));cache.evictAfterCommit("pages");return get("site_pages",id);}
 @PutMapping("/pages/{id}") @Transactional public Map<String,Object> updatePage(@PathVariable long id,@Valid @RequestBody PageRequest r){require(jdbc.update("UPDATE site_pages SET slug=?,title=?,content=?,sort_order=?,active=?,seo_title=?,seo_description=?,show_in_footer=?,rich_text=?,updated_at=NOW() WHERE id=?",r.slug(),r.title(),clean(r),r.sortOrder(),r.active(),r.seoTitle(),r.seoDescription(),!Boolean.FALSE.equals(r.showInFooter()),Boolean.TRUE.equals(r.richText()),id));cache.evictAfterCommit("pages");return get("site_pages",id);}
 @DeleteMapping("/pages/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) @Transactional public void deletePage(@PathVariable long id){require(jdbc.update("DELETE FROM site_pages WHERE id=?",id));cache.evictAfterCommit("pages");}
 public record FaqRequest(@NotBlank @Size(max=300) String question, @NotBlank @Size(max=10000) String answer, @NotNull @Min(0) Integer sortOrder,@NotNull Boolean active) {}
 @GetMapping("/faqs") public List<Map<String,Object>> listFaq(){return jdbc.queryForList("SELECT id,question,answer,sort_order AS \"sortOrder\",active FROM site_faqs ORDER BY sort_order,id");}
 @GetMapping("/faqs/{id}") public Map<String,Object> getFaq(@PathVariable long id){return get("site_faqs",id);}
 @PostMapping("/faqs") @ResponseStatus(HttpStatus.CREATED) @Transactional public Map<String,Object> createFaq(@Valid @RequestBody FaqRequest r){Long id=jdbc.queryForObject("INSERT INTO site_faqs(question,answer,sort_order,active) VALUES (?,?,?,?) RETURNING id",Long.class,r.question(),r.answer(),r.sortOrder(),r.active());cache.evictAfterCommit("faqs");return get("site_faqs",id);}
 @PutMapping("/faqs/{id}") @Transactional public Map<String,Object> updateFaq(@PathVariable long id,@Valid @RequestBody FaqRequest r){require(jdbc.update("UPDATE site_faqs SET question=?,answer=?,sort_order=?,active=?,updated_at=NOW() WHERE id=?",r.question(),r.answer(),r.sortOrder(),r.active(),id));cache.evictAfterCommit("faqs");return get("site_faqs",id);}
 @DeleteMapping("/faqs/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) @Transactional public void deleteFaq(@PathVariable long id){require(jdbc.update("DELETE FROM site_faqs WHERE id=?",id));cache.evictAfterCommit("faqs");}
 public record SocialRequest(@NotBlank @Size(max=50) @Pattern(regexp="[a-z0-9-]+") String platform, @NotBlank @Size(max=500) @Pattern(regexp="https://[^\\s\\\\]+") String url, @NotNull @Min(0) Integer sortOrder,@NotNull Boolean active) {}
 @GetMapping("/social-links") public List<Map<String,Object>> listSocial(){return jdbc.queryForList("SELECT id,platform,url,sort_order AS \"sortOrder\",active FROM site_social_links ORDER BY sort_order,id");}
 @GetMapping("/social-links/{id}") public Map<String,Object> getSocial(@PathVariable long id){return get("site_social_links",id);}
 @PostMapping("/social-links") @ResponseStatus(HttpStatus.CREATED) @Transactional public Map<String,Object> createSocial(@Valid @RequestBody SocialRequest r){Long id=jdbc.queryForObject("INSERT INTO site_social_links(platform,url,sort_order,active) VALUES (?,?,?,?) RETURNING id",Long.class,r.platform(),r.url(),r.sortOrder(),r.active());cache.evictAfterCommit("socialLinks");return get("site_social_links",id);}
 @PutMapping("/social-links/{id}") @Transactional public Map<String,Object> updateSocial(@PathVariable long id,@Valid @RequestBody SocialRequest r){require(jdbc.update("UPDATE site_social_links SET platform=?,url=?,sort_order=?,active=?,updated_at=NOW() WHERE id=?",r.platform(),r.url(),r.sortOrder(),r.active(),id));cache.evictAfterCommit("socialLinks");return get("site_social_links",id);}
 @DeleteMapping("/social-links/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) @Transactional public void deleteSocial(@PathVariable long id){require(jdbc.update("DELETE FROM site_social_links WHERE id=?",id));cache.evictAfterCommit("socialLinks");}
}

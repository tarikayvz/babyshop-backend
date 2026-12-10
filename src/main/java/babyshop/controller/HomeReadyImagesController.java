package babyshop.controller;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import babyshop.exception.ApiException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
@RestController
public class HomeReadyImagesController {
 private final JdbcTemplate jdbc;
 public HomeReadyImagesController(JdbcTemplate jdbc){this.jdbc=jdbc;}
 public record Tile(int slot,String imageUrl,String caption){}
 public record Input(@NotBlank @Size(max=500) String imageUrl,@NotBlank @Size(max=100) String caption){}
 @GetMapping({"/api/site/home-ready-images","/api/admin/site/home-ready-images"})
 public List<Tile> list(){return jdbc.query("select slot,image_url,caption from home_ready_images order by slot, position",(r,n)->new Tile(r.getInt(1),r.getString(2),r.getString(3)));}
 @PutMapping("/api/admin/site/home-ready-images/{slot}")
 public Tile save(@PathVariable int slot,@Valid @RequestBody Input input){
 check(slot); String url=input.imageUrl().trim();
 if(!url.matches("/uploads/products/[A-Za-z0-9._-]+") || url.contains("..")) throw new ApiException(HttpStatus.BAD_REQUEST,"INVALID_IMAGE","Geçersiz görsel adresi.");
 jdbc.update("insert into home_ready_images(slot,image_url,caption) values (?,?,?) on conflict(slot,position) do update set image_url=excluded.image_url,caption=excluded.caption",slot,url,input.caption().trim());return new Tile(slot,url,input.caption().trim());}
 @DeleteMapping("/api/admin/site/home-ready-images/{slot}") @ResponseStatus(HttpStatus.NO_CONTENT)
 public void reset(@PathVariable int slot){check(slot);jdbc.update("delete from home_ready_images where slot=?",slot);}
 public record Batch(@NotEmpty @Size(max=12) List<@Valid Input> images){}
 @PutMapping("/api/admin/site/home-ready-images/{slot}/photos")
 @org.springframework.transaction.annotation.Transactional
 public List<Tile> savePhotos(@PathVariable int slot,@Valid @RequestBody Batch batch){
 check(slot);
 for(Input input:batch.images()){String url=input.imageUrl().trim();if(!url.matches("/uploads/products/[A-Za-z0-9._-]+")||url.contains(".."))throw new ApiException(HttpStatus.BAD_REQUEST,"INVALID_IMAGE","Geçersiz görsel adresi.");}
 jdbc.update("delete from home_ready_images where slot=?",slot);
 int pos=0;for(Input input:batch.images())jdbc.update("insert into home_ready_images(slot,position,image_url,caption) values (?,?,?,?)",slot,pos++,input.imageUrl().trim(),input.caption().trim());
 return list();}
 private void check(int slot){if(slot<1||slot>3)throw new ApiException(HttpStatus.BAD_REQUEST,"INVALID_SLOT","Görsel sırası 1-3 olmalı.");}
}

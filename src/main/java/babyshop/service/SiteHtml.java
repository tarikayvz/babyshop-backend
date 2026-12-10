package babyshop.service;
import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;
public final class SiteHtml {
 private SiteHtml(){}
 public static String clean(String html){
  var safe=Safelist.relaxed().addTags("u","s","h1","h2","h3","font").addAttributes("font","color","size").addAttributes("img","alt").addProtocols("img","src","https","http").preserveRelativeLinks(true);
  return Jsoup.clean(html,"https://babyshop.invalid/",safe);
 }
}

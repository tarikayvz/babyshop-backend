package babyshop.filter;

import java.io.IOException;
import java.util.Map;
import java.util.HashMap;
import java.util.List;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;
import org.springframework.core.annotation.Order;
import org.springframework.web.filter.OncePerRequestFilter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
@Order(-200)
public class AccountRateLimitFilter extends OncePerRequestFilter {
    private static final Map<String,Integer> LIMITS = Map.of(
        "/api/auth/login",10, "/api/auth/register",5,
        "/api/auth/forgot-password",5, "/api/auth/resend-verification",5,
        "/api/auth/reset-password",10, "/api/auth/verify-email",10,
        "/api/auth/change-password",5, "/api/contact",5);
    private final StringRedisTemplate redis;
    private static final DefaultRedisScript<Long> SCRIPT = new DefaultRedisScript<>("""
        local count = tonumber(redis.call('GET', KEYS[1]) or '0')
        local ttl = redis.call('PTTL', KEYS[1])
        if ttl < 0 then
            redis.call('SET', KEYS[1], '1', 'PX', 60000)
            return 0
        end
        if count >= tonumber(ARGV[1]) then
            return math.max(1, math.ceil(ttl / 1000))
        end
        redis.call('INCR', KEYS[1])
        return 0
        """, Long.class);

    public AccountRateLimitFilter(StringRedisTemplate redis) {
        this.redis = redis;
    }

    private long distributedRetryAfter(String key, int limit) {
        try {
            Long result = redis.execute(SCRIPT, List.of("babyshop:ratelimit:v1:" + key), Integer.toString(limit));
            if (result != null) return result;
        } catch (DataAccessException ex) {
            // Preserve a bounded per-instance limit during Redis outages.
        }
        return retryAfter(key, limit);
    }

    private record Window(long start, int count) {}
    private final Map<String,Window> windows = new HashMap<>();
    private long lastCleanup;
    private synchronized long retryAfter(String key, int limit) {
        long now = System.nanoTime() / 1_000_000L;
        if (now - lastCleanup >= 60000 || windows.size() >= 20000) {
            windows.entrySet().removeIf(e -> now - e.getValue().start() >= 60000);
            lastCleanup = now;
        }
        Window w = windows.get(key);
        if (w == null || now - w.start() >= 60000) {
            if (w == null && windows.size() >= 20000) return 60;
            windows.put(key,new Window(now,1));
            return 0;
        }
        if (w.count() >= limit) return Math.max(1,(60000 - (now-w.start())+999)/1000);
        windows.put(key,new Window(w.start(),w.count()+1));
        return 0;
    }
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
        String path = request.getServletPath();
        Integer limit = LIMITS.get(path);
        if (limit != null && "POST".equals(request.getMethod())) {
            long retry = distributedRetryAfter(request.getRemoteAddr()+"|"+path,limit);
            if (retry > 0) {
                response.setStatus(429);
                response.setHeader("Retry-After",Long.toString(retry));
                response.setHeader("Cache-Control","no-store");
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"status\":429,\"code\":\"RATE_LIMIT_EXCEEDED\",\"message\":\"Cok fazla istek. Daha sonra tekrar deneyin.\"}");
                return;
            }
        }
        chain.doFilter(request,response);
    }
}

package com.pos.system.auth;
import org.springframework.data.redis.core.StringRedisTemplate; import org.springframework.stereotype.Service; import java.time.Duration;
@Service public class RateLimiter { private final StringRedisTemplate redis; public RateLimiter(StringRedisTemplate redis){this.redis=redis;} public boolean allow(String key,long limit,Duration window){String k="pos:rate:"+key; Long n=redis.opsForValue().increment(k); if(n!=null&&n==1)redis.expire(k,window); return n!=null&&n<=limit;} }

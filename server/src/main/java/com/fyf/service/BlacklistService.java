package com.fyf.service;

import com.fyf.mapper.UserMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.RedisSystemException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * 黑名单缓存统一入口。
 * 缓存 key 固定为 black:user:{userId}；
 * 空黑名单写入 EMPTY 占位，避免每次请求都穿透数据库。
 */
@Slf4j
@Service
public class BlacklistService {

    public static final String KEY_PREFIX = "black:user:";
    private static final String LEGACY_KEY_PREFIX = "user:black:";
    private static final String EMPTY = "EMPTY";
    private static final long TTL_MINUTES = 60;

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Autowired
    private UserMapper userMapper;

    /**
     * 获取某个用户拉黑的所有用户ID。
     * Redis 为空（没有该 key，或只有 EMPTY）时回查数据库并回填缓存。
     */
    public Set<Long> getBlackUserIds(Long userId) {
        if (userId == null) {
            return Collections.emptySet();
        }
        String key = KEY_PREFIX + userId;
        Set<String> members;
        try {
            members = stringRedisTemplate.opsForSet().members(key);
        } catch (RedisConnectionFailureException | RedisSystemException e) {
            log.warn("Redis 不可用，黑名单降级查库，userId={}", userId, e);
            return queryFromDb(userId);
        }

        if (members == null || members.isEmpty()) {
            Set<Long> dbSet = queryFromDb(userId);
            cacheBlackList(key, dbSet);
            return dbSet;
        }

        Set<Long> result = new HashSet<>(members.size());
        boolean hasEmpty = false;
        for (String member : members) {
            if (EMPTY.equals(member)) {
                hasEmpty = true;
                continue;
            }
            try {
                result.add(Long.valueOf(member));
            } catch (NumberFormatException e) {
                log.warn("黑名单缓存存在非法值，userId={}, value={}", userId, member);
            }
        }
        if (result.isEmpty() && hasEmpty) {
            return Collections.emptySet();
        }
        return result;
    }

    public boolean isBlack(Long userId, Long targetUser) {
        if (userId == null || targetUser == null) {
            return false;
        }
        return getBlackUserIds(userId).contains(targetUser);
    }

    public void addBlack(Long userId, Long targetUser) {
        if (userId == null || targetUser == null) {
            return;
        }
        String key = KEY_PREFIX + userId;
        try {
            stringRedisTemplate.opsForSet().remove(key, EMPTY);
            stringRedisTemplate.opsForSet().add(key, targetUser.toString());
            stringRedisTemplate.expire(key, TTL_MINUTES, TimeUnit.MINUTES);
            stringRedisTemplate.delete(LEGACY_KEY_PREFIX + userId);
        } catch (RedisConnectionFailureException | RedisSystemException e) {
            log.warn("Redis 不可用，黑名单缓存更新失败，userId={}", userId, e);
        }
    }

    public void removeBlack(Long userId, Long targetUser) {
        if (userId == null || targetUser == null) {
            return;
        }
        String key = KEY_PREFIX + userId;
        try {
            stringRedisTemplate.opsForSet().remove(key, targetUser.toString());
            stringRedisTemplate.delete(LEGACY_KEY_PREFIX + userId);
        } catch (RedisConnectionFailureException | RedisSystemException e) {
            log.warn("Redis 不可用，黑名单缓存更新失败，userId={}", userId, e);
        }
    }

    private Set<Long> queryFromDb(Long userId) {
        Set<Long> dbSet = userMapper.queryBlackAuthorByUserId(userId);
        return dbSet == null ? Collections.emptySet() : dbSet;
    }

    private void cacheBlackList(String key, Set<Long> ids) {
        try {
            if (ids.isEmpty()) {
                stringRedisTemplate.opsForSet().add(key, EMPTY);
            } else {
                stringRedisTemplate.opsForSet().add(key,
                        ids.stream().map(String::valueOf).toArray(String[]::new));
            }
            stringRedisTemplate.expire(key, TTL_MINUTES, TimeUnit.MINUTES);
        } catch (RedisConnectionFailureException | RedisSystemException e) {
            log.warn("黑名单缓存回填失败，key={}", key, e);
        }
    }
}

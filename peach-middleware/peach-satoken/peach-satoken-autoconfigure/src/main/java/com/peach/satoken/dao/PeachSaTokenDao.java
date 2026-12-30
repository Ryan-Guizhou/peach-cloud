package com.peach.satoken.dao;

import com.peach.redis.tool.RedisDao;
import com.peach.redis.tool.RedisDaoImpl;
import com.peach.redis.tool.autoconfigure.RedisToolProperties;
import cn.dev33.satoken.dao.SaTokenDao;
import cn.dev33.satoken.session.SaSession;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalTimeSerializer;
import com.peach.common.util.DateUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.jedis.JedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;

import jakarta.annotation.PostConstruct;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;


/**
 * PeachSa令牌数据访问。
 * 负责 Sa-Token 的字符串、对象、过期时间与搜索操作，底层通过项目内 Redis 连接工厂构建模板。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/10/10 15:30
 */
@Slf4j
public class PeachSaTokenDao implements SaTokenDao {

    /**
     * 时间格式化器。
     */
    public static final DateTimeFormatter TIME_FORMATTER = DateUtil.TIME_ONLY_FORMATTER;

    /**
     * 日期格式化器。
     */
    public static final DateTimeFormatter DATE_FORMATTER = DateUtil.LOCAL_DATE_FORMATTER;

    /**
     * 日期时间格式化器。
     */
    public static final DateTimeFormatter DATE_TIME_FORMATTER = DateUtil.LOCAL_DATE_TIME_FORMATTER;

    /**
     * SCAN 单轮迭代提示量，不是返回数量限制。
     */
    private static final int SEARCH_SCAN_BATCH_SIZE = 500;
    /**
     * 管理端查询默认保留结果上限，避免大量会话键导致堆内存耗尽。
     */
    private static final int DEFAULT_SEARCH_MAX_MATCHES = 50_000;

    private final RedisConnectionFactory redisConnectionFactory;
    private final int searchMaxMatches;

    /**
     * JSON 反序列化对象。
     */
    public ObjectMapper objectMapper;

    private RedisDao redisDao;

    private boolean initialized = false;

    /**
     * 创建 Sa-Token DAO。
     *
     * @param redisConnectionFactory Redis 连接工厂
     */
    public PeachSaTokenDao(RedisConnectionFactory redisConnectionFactory) {
        this(redisConnectionFactory, DEFAULT_SEARCH_MAX_MATCHES);
    }

    /**
     * 创建带可控搜索结果上限的 Sa-Token DAO。
     *
     * @param redisConnectionFactory Redis 连接工厂
     * @param searchMaxMatches 管理端搜索允许累积的最大唯一键数量，必须大于零
     */
    public PeachSaTokenDao(RedisConnectionFactory redisConnectionFactory, int searchMaxMatches) {
        this.redisConnectionFactory = Objects.requireNonNull(redisConnectionFactory, "redisConnectionFactory");
        if (searchMaxMatches < 1) {
            throw new IllegalArgumentException("Sa-Token searchMaxMatches must be positive");
        }
        this.searchMaxMatches = searchMaxMatches;
    }

    /**
     * 保留直接以 JedisConnectionFactory 构造的历史调用方式。
     *
     * @param jedisConnectionFactory Jedis 连接工厂
     */
    public PeachSaTokenDao(JedisConnectionFactory jedisConnectionFactory) {
        this((RedisConnectionFactory) jedisConnectionFactory);
    }

    @PostConstruct
    @Override
    public void init() {
        if (initialized) {
            return;
        }

        objectMapper = createObjectMapper();
        // Sa-Token 与网关共享文本凭证，会话对象按既有 JSON 格式读写。
        StringRedisTemplate template = new StringRedisTemplate(redisConnectionFactory);
        String mode = redisConnectionFactory instanceof JedisConnectionFactory jedis
                && jedis.getClusterConfiguration() != null ? "cluster" : "standalone";
        redisDao = new RedisDaoImpl(template, new RedisToolProperties(), mode);
        this.initialized = true;
    }

    /**
     * 创建并配置 JSON 序列化器。
     *
     * @return 配置完成的 JSON 序列化器
     */
    private ObjectMapper createObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

        JavaTimeModule timeModule = new JavaTimeModule();
        timeModule.addSerializer(new LocalDateTimeSerializer(DATE_TIME_FORMATTER));
        timeModule.addDeserializer(LocalDateTime.class, new LocalDateTimeDeserializer(DATE_TIME_FORMATTER));
        timeModule.addSerializer(new LocalDateSerializer(DATE_FORMATTER));
        timeModule.addDeserializer(LocalDate.class, new LocalDateDeserializer(DATE_FORMATTER));
        timeModule.addSerializer(new LocalTimeSerializer(TIME_FORMATTER));
        timeModule.addDeserializer(LocalTime.class, new LocalTimeDeserializer(TIME_FORMATTER));
        mapper.registerModule(timeModule);

        return mapper;
    }

    @Override
    public String get(String key) {
        return (String) redisDao.vGet(key);
    }

    /** 原子竞争服务间凭证，沿用 Sa-Token 的永不过期语义。 */
    public boolean saveSharedTokenIfAbsent(String key, String candidate, long ttl) {
        return ttl == SaTokenDao.NEVER_EXPIRE
                ? redisDao.vSetIfAbsent(key, candidate)
                : redisDao.vSetIfAbsent(key, candidate, Duration.ofSeconds(ttl));
    }

    @Override
    public void set(String key, String value, long timeout) {
        if (timeout == 0 || timeout <= SaTokenDao.NOT_VALUE_EXPIRE) {
            return;
        }
        if (timeout == SaTokenDao.NEVER_EXPIRE) {
            redisDao.vSet(key, value);
        } else {
            redisDao.vSet(key, value, timeout);
        }
    }

    @Override
    public void update(String key, String value) {
        long expire = getTimeout(key);
        if (expire == SaTokenDao.NOT_VALUE_EXPIRE) {
            return;
        }
        this.set(key, value, expire);
    }

    @Override
    public void delete(String key) {
        redisDao.delete(key);
    }

    // 获取字符串值的剩余过期时间。
    @Override
    public long getTimeout(String key) {
        long millis = redisDao.ttl(key);
        // Redis TTL 按最近的整秒返回，负值为 Sa-Token 约定的状态码。
        return millis < 0 ? millis : Math.round((double) millis / TimeUnit.SECONDS.toMillis(1));
    }

    // 更新字符串值过期时间。
    @Override
    public void updateTimeout(String key, long timeout) {
        if (timeout == SaTokenDao.NEVER_EXPIRE) {
            redisDao.persist(key);
        } else if (timeout <= 0) {
            redisDao.delete(key);
        } else {
            redisDao.expire(key, Duration.ofSeconds(timeout));
        }
    }

    @Override
    public Object getObject(String key) {
        String json = get(key);
        try {
            return json == null ? null : objectMapper.readValue(json, Object.class);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to decode Sa-Token session", ex);
        }
    }

    @Override
    public <T> T getObject(String key, Class<T> classType) {
        Object value = getObject(key);
        if (value == null || classType == null) {
            return null;
        }
        if (classType.isInstance(value)) {
            return classType.cast(value);
        }
        return objectMapper.convertValue(value, classType);
    }

    @Override
    public void setObject(String key, Object object, long timeout) {
        if (timeout == 0 || timeout <= SaTokenDao.NOT_VALUE_EXPIRE) {
            return;
        }
        try {
            set(key, objectMapper.writeValueAsString(object), timeout);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to encode Sa-Token session", ex);
        }
    }

    @Override
    public void updateObject(String key, Object object) {
        long expire = getObjectTimeout(key);
        if (expire == SaTokenDao.NOT_VALUE_EXPIRE) {
            return;
        }
        this.setObject(key, object, expire);
    }

    @Override
    public void deleteObject(String key) {
        redisDao.delete(key);
    }

    // 获取对象值剩余过期时间。
    @Override
    public long getObjectTimeout(String key) {
        return getTimeout(key);
    }

    // 更新对象值过期时间。
    @Override
    public void updateObjectTimeout(String key, long timeout) {
        updateTimeout(key, timeout);
    }

    @Override
    public SaSession getSession(String sessionId) {
        return getObject(sessionId, SaSession.class);
    }

    @Override
    public void setSession(SaSession session, long timeout) {
        if (session == null) {
            return;
        }
        setObject(session.getId(), session, timeout);
    }

    @Override
    public void updateSession(SaSession session) {
        if (session == null) {
            return;
        }
        updateObject(session.getId(), session);
    }

    @Override
    public void deleteSession(String sessionId) {
        deleteObject(sessionId);
    }

    // 获取 Sa-Token Session 剩余过期时间。
    @Override
    public long getSessionTimeout(String sessionId) {
        return getObjectTimeout(sessionId);
    }

    // 更新 Sa-Token Session 过期时间。
    @Override
    public void updateSessionTimeout(String sessionId, long timeout) {
        updateObjectTimeout(sessionId, timeout);
    }

    @Override
    public List<String> searchData(String prefix, String keyword, int start, int size, boolean sortType) {
        if (size < -1) {
            throw new IllegalArgumentException("Sa-Token search size must be -1 or nonnegative");
        }
        if (size == 0) {
            return List.of();
        }
        Set<Object> keys = redisDao.scan(prefix + "*" + keyword + "*", SEARCH_SCAN_BATCH_SIZE, searchMaxMatches);
        if (keys.isEmpty()) {
            return List.of();
        }
        // SCAN returns no consistent snapshot; sort explicitly for deterministic pagination.
        List<String> list = new ArrayList<>(keys.size());
        keys.forEach(key -> list.add((String) key));
        Collections.sort(list);
        if (!sortType) {
            Collections.reverse(list);
        }
        int fromIndex = Math.max(start, 0);
        if (fromIndex >= list.size()) {
            return List.of();
        }
        int toIndex = size == -1 ? list.size() : (int) Math.min((long) fromIndex + size, list.size());
        return new ArrayList<>(list.subList(fromIndex, toIndex));
    }
}

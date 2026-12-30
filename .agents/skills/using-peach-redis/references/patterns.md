# Redis 接入样例

## 键值与 TTL

调用方核对 peach-redis-tool-starter，构造器注入 com.peach.redis.tool.RedisDao。key 由当前模块键工厂生成，包含必要的应用与业务隔离。value 为允许缓存的数据，ttl 为业务校验后的 java.time.Duration。以下写入片段位于返回 boolean 的方法，ttl 必须大于零。

```java
return redisDao.vSet(key, value, ttl);
```

当前 RedisDaoImpl 的 vSet 正常执行后返回 true，Redis 调用异常直接传播，不能仅凭 boolean 推断所有失败都会返回 false。读取放在独立查询方法中，避免示例中的“先写再读”被当成缓存查询模式：

```java
Object cached = redisDao.vGet(key);
return cached;
```

该片段返回 Object；读取为空按业务契约回源，回填沿上方写入方式处理。转换为业务类型时核对写入方 codec 与已有数据。失效使用 redisDao.delete(key)，其 false 可能表示键已不存在，不自动视为业务失败。

### 带过期的重复提交标记

以下片段放在业务方法中。通过构造器注入 `RedisDao`。调用方提供 `submissionKey` 和 `dedupWindow`，前者包含应用、业务、机构与请求标识，后者为满足当前接口要求的正数毫秒级窗口。这里的 `onDuplicateSubmission` 是业务自己的重复受理结果，不代表上次提交已完成。

```java
if (!redisDao.vSetIfAbsent(submissionKey, "accepted", dedupWindow)) {
    return onDuplicateSubmission();
}
return submitOrder(command);
```

本例仅限短窗口防重复。标记写入后业务仍可能失败或结果未知，重复请求应查询权威订单状态或返回待确认。Redis 调用异常按依赖故障处理。业务要求跨重试严格幂等时，以数据库唯一约束或持久幂等记录收口。

## 查询缓存与失效

依赖 peach-redis-multicache-starter。下面方法依据 ProductAnnotationCacheExample 摘编，Product 和 productStore 是该 quickstart 的演示模型与内存 Store，业务模块应使用自身真实查询服务，不能依赖 quickstart。Cacheable/CacheEvict 来自 org.springframework.cache.annotation；CACHE_NAME 是该类已有常量。

```java
@Cacheable(sync = true, cacheNames = CACHE_NAME, key = "#productId")
public Product getById(String productId) {
    return productStore.findById(productId);
}

@CacheEvict(cacheNames = CACHE_NAME, key = "#productId")
public void evict(String productId) {
    log.info("Product cache evicted, productId={}", productId);
}
```

以上为省略 Javadoc 的方法摘编，日志类沿用 @Slf4j。命中结果由调用方作为查询结果使用。样例依赖默认缓存管理器；目标模块已有 cacheResolver 时保留它。读写必须使用同一缓存名和 key，失效入口需通过 Spring 代理调用；事务写流程按提交结果安排失效，不能以同类自调用或未提交时的一次删除保证一致性。缓存空值和 TTL 按当前配置及业务允许范围确定。

## 分布式锁与带过期条件写入

锁模板依赖 peach-redission-distributedlock-starter，构造器注入 com.peach.redission.distrbutedlock.support.DistributedLockTemplate（保留源码历史拼写）。片段摘自 InventoryTemplateLockExample，位于返回 int 的 deduct 方法；sku/amount 已由业务校验，stockStore 为 quickstart 的 InventoryStockStore。

```java
return distributedLockTemplate.call("inventory-template", sku,
        () -> stockStore.deduct(sku, amount));
```

返回值为剩余库存；锁失败按调用方现有异常契约处理，不降级为无锁执行。生产实现替换为真实库存服务和隔离键，临界区的事务必须在释放锁前完成；模板负责释放锁，业务不再次解锁。等待预算按现有重载和配置核对，不复制演示竞争线程。

只需带 TTL 的条件写入时，RedisDao 提供 vSetIfAbsent(key, value, ttl)。ttl 至少为 1 毫秒；返回 true 表示本次写入成功，false 表示未获得条件写入；它不包含锁所有权令牌、续租或安全释放，不能当作上述锁模板的替代。带过期计数也不能由 increaseNum 与 expire 两次命令拼成原子操作。

## 其他常用场景

| 场景 | 同时处理的业务契约 |
| --- | --- |
| 普通计数 | increaseNum/decreaseNum 返回变更后的值；递减可为负数，不提供余额下限，也不附带首次计数 TTL |
| 模式扫描 | 业务前缀、扫描超时和返回范围，count 为批次提示 |
| Stream/延迟队列 | 消费完成、ACK、重复处理和恢复 |
| Bloom | 可接受误判范围、容量与回查权威数据 |

## 合并后的场景与扩展

Redis 接入见 [peach-redis README](../../../../peach-middleware/peach-redis/README.md)，可运行示例在 `peach-redis-quickstart`。Redisson 接入见 [peach-redission README](../../../../peach-middleware/peach-redission/README.md)，可运行示例在 `peach-redission-quickstart`。业务依赖仍按能力选择 starter，不依赖聚合示例。quickstart 目录不放 Markdown。

动态缓存解析参考 ScopedCacheExample 和同目录 ScopedCacheResolver：限定 catalog / inventory，由解析器动态组装 scoped-product:catalog 与 scoped-product:inventory，无需预注册；注解与手动失效共享缓存名和 key，必须经 Spring 代理调用。不要按任意用户输入无限创建缓存实例。

Bloom provider 包和 META-INF/services 完整展示 KeyNamingStrategy、CodecProvider、BloomScalePolicy 三个扩展；示例采用 StringCodec 与固定倍增，参数或溢出明确失败。命名/编码变化需核对存量数据兼容性；BloomWarmupHandler 演示多个命名空间的小批量预热，生产通过 BloomFilterManager 获取动态句柄，rebuild 回调分页读取权威数据并追平并发增量。只有完整同步后的 DEFINITELY_NOT_EXIST 可跳过查询，UNKNOWN 与 MIGHT_EXIST 都要查权威源。

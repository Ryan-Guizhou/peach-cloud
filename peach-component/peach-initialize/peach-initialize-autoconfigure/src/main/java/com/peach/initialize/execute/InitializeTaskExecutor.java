package com.peach.initialize.execute;

import com.peach.initialize.base.AbstractAppCommandLineHandler;
import com.peach.initialize.base.AbstractAppStartedEventHandler;
import com.peach.initialize.base.InitializeFailurePolicy;
import com.peach.initialize.base.InitializeHandler;
import com.peach.initialize.config.InitializeProperties;
import com.peach.initialize.constant.InitializeHandlerType;
import com.peach.initialize.execute.InitializeTaskResult.Status;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.util.ClassUtils;

import java.lang.reflect.Method;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * 按阶段发现任务并保存当前应用上下文内的执行结果。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/28 10:55
 */
@Slf4j
public class InitializeTaskExecutor {

    /**
     * 只接受已有生命周期，避免错误类型导致任务静默丢失。
     */
    private static final Set<String> STAGES = Set.of(InitializeHandlerType.APP_INITIALIZING_BEAN,
            InitializeHandlerType.APP_POSTCNSTRUCT, InitializeHandlerType.APP_EVENT_LISTENER,
            InitializeHandlerType.APP_COMMAND_LINE_RUNNER);

    private final InitializeProperties properties;
    private final Map<String, InitializeTaskResult> results = new ConcurrentHashMap<>();

    /**
     * 创建初始化任务执行器并检查慢任务阈值。
     *
     * @param properties 初始化任务配置
     * @throws IllegalArgumentException 慢任务阈值为空或非正数时抛出
     */
    public InitializeTaskExecutor(InitializeProperties properties) {
        this.properties = properties;
        Duration threshold = properties.getSlowTaskThreshold();
        if (threshold == null || threshold.isNegative() || threshold.isZero()) {
            throw new IllegalArgumentException("Slow task threshold must be positive");
        }
    }

    /**
     * 返回当前上下文已登记的任务快照，后续状态变化不回写已返回的映射。
     *
     * @return 按任务标识索引的只读结果
     */
    public Map<String, InitializeTaskResult> results() {
        return Map.copyOf(results);
    }

    /**
     * 在当前阶段执行前校验任务，必要任务失败时仍输出阶段摘要。
     *
     * @param context 当前上下文
     * @param stage 生命周期标识
     */
    public void execute(ConfigurableApplicationContext context, String stage) {
        long start = System.nanoTime();
        List<Task> tasks = discover(context, stage);
        if (tasks.isEmpty()) {
            return;
        }
        try {
            for (Task task : tasks) {
                executeTask(context, task);
            }
        } finally {
            Map<Status, Integer> counts = new EnumMap<>(Status.class);
            for (Task task : tasks) {
                counts.merge(results.get(task.name()).status(), 1, Integer::sum);
            }
            log.info("Initialization finished, stage={}, success={}, failed={}, skipped={}, pending={}, durationMs={}",
                    stage, counts.getOrDefault(Status.SUCCESS, 0), counts.getOrDefault(Status.FAILED, 0),
                    counts.getOrDefault(Status.SKIPPED, 0), counts.getOrDefault(Status.PENDING, 0),
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start));
        }
    }

    /**
     * 保留自定义类型方法的运行时判断，对标准后期处理器先按声明类型过滤。
     *
     * @param context 当前上下文
     * @param stage 当前阶段
     * @return 通过校验的有序任务
     * @throws IllegalStateException 任务元数据无效或名称重复
     */
    private List<Task> discover(ConfigurableApplicationContext context, String stage) {
        List<Task> tasks = new ArrayList<>();
        // 保留旧版对无法提前推断产品类型的 FactoryBean 的发现能力。
        for (String bean : context.getBeanNamesForType(InitializeHandler.class, true, true)) {
            if (belongsToAnotherStage(context.getType(bean, false), stage)) {
                continue;
            }
            InitializeHandler handler = context.getBean(bean, InitializeHandler.class);
            String type = handler.type();
            if (type == null || !STAGES.contains(type)) {
                throw new IllegalStateException("Unknown initialization stage for " + bean);
            }
            if (!stage.equals(type)) {
                continue;
            }
            Task task = resolveTask(bean, stage, handler);
            if (results.putIfAbsent(task.name(), task.result(Status.PENDING, null, null, 0, null)) != null) {
                throw new IllegalStateException("Duplicate initialization task " + task.name());
            }
            tasks.add(task);
        }
        tasks.sort(Comparator.comparingInt(Task::order).thenComparing(Task::name));
        return tasks;
    }

    /**
     * 按业务标识合并任务默认值与外部开关，禁止跳过必要任务。
     *
     * @param bean 处理器注册名
     * @param stage 当前阶段
     * @param handler 处理器实例
     * @return 当前阶段的执行计划
     * @throws IllegalStateException 处理器声明或开关不合法
     */
    private Task resolveTask(String bean, String stage, InitializeHandler handler) {
        String declared = handler.taskName();
        String name = declared == null ? bean : declared;
        Integer order = handler.executeOrder();
        InitializeFailurePolicy policy = handler.failurePolicy();
        if (name.isBlank() || order == null || policy == null) {
            throw new IllegalStateException("Invalid initialization task metadata for " + bean);
        }
        InitializeProperties.Task config = properties.getTasks().get(name);
        Boolean enabled = config == null ? null : config.getEnabled();
        boolean optional = handler.optional();
        if (!optional && Boolean.FALSE.equals(enabled)) {
            throw new IllegalStateException("Cannot disable required initialization task " + name);
        }
        boolean active = !optional || (enabled == null ? handler.enabledByDefault() : enabled);
        return new Task(name, stage, order, policy, handler, active);
    }

    /**
     * 只有未覆写阶段方法的标准基类可以在创建 Bean 前确定执行阶段。
     *
     * @param type Spring 预测的处理器类型
     * @param stage 目标阶段
     * @return 是否可以跳过实例化
     */
    private boolean belongsToAnotherStage(Class<?> type, String stage) {
        Method method = type == null ? null : ClassUtils.getMethodIfAvailable(ClassUtils.getUserClass(type), "type");
        if (method == null) {
            return false;
        }
        Class<?> owner = method.getDeclaringClass();
        return (owner == AbstractAppStartedEventHandler.class && !InitializeHandlerType.APP_EVENT_LISTENER.equals(stage))
                || (owner == AbstractAppCommandLineHandler.class && !InitializeHandlerType.APP_COMMAND_LINE_RUNNER.equals(stage));
    }

    /**
     * 必要任务不能通过开关跳过，业务异常按任务策略传播。
     *
     * @param context 当前上下文
     * @param task 已登记任务
     */
    private void executeTask(ConfigurableApplicationContext context, Task task) {
        Instant start = Instant.now();
        long nanos = System.nanoTime();
        results.put(task.name(), task.result(Status.RUNNING, start, null, 0, null));
        Status status = Status.FAILED;
        String errorType = null;
        try {
            if (!task.active() || !task.handler().applicable()) {
                status = Status.SKIPPED;
                return;
            }
            task.handler().executeInitialize(context);
            status = Status.SUCCESS;
        } catch (RuntimeException | Error exception) {
            errorType = exception.getClass().getName();
            if (exception instanceof Error || task.policy() == InitializeFailurePolicy.FAIL_FAST) {
                throw exception;
            }
        } finally {
            long elapsed = System.nanoTime() - nanos;
            long millis = TimeUnit.NANOSECONDS.toMillis(elapsed);
            results.put(task.name(), task.result(status, start, Instant.now(), millis, errorType));
            if (status == Status.FAILED) {
                log.error("Initialization failed, stage={}, task={}, policy={}, durationMs={}, errorType={}",
                        task.stage(), task.name(), task.policy(), millis, errorType);
            } else if (Duration.ofNanos(elapsed).compareTo(properties.getSlowTaskThreshold()) >= 0) {
                log.warn("Slow initialization task, task={}, status={}, durationMs={}", task.name(), status, millis);
            } else {
                log.debug("Initialization task finished, task={}, status={}, durationMs={}", task.name(), status, millis);
            }
        }
    }

    /**
     * 固定同一阶段的排序与失败策略，避免执行期间重复读取处理器元数据。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/28 10:55
     */
    private record Task(String name, String stage, int order, InitializeFailurePolicy policy,
                        InitializeHandler handler, boolean active) {

        private InitializeTaskResult result(Status status, Instant start, Instant end, long duration, String error) {
            return new InitializeTaskResult(name, stage, order, policy, status, start, end, duration, error);
        }
    }
}

package com.peach.captcha.limit;

import com.peach.captcha.CaptchaProperties;
import com.peach.captcha.constant.CaptchaConst;
import com.peach.captcha.constant.CaptchaEnum;
import com.peach.captcha.key.CaptchaRedisKey;
import com.peach.captcha.model.CaptchaVO;
import com.peach.captcha.service.CaptchaCacheService;
import com.peach.common.key.KeyBuilder;
import com.peach.common.response.Response;
import com.peach.common.response.StatusEnum;
import com.peach.common.util.StringUtil;

/**
 * 按客户端标识限制验证码获取、校验和二次验证的请求频率，校验失败次数超限后暂时限制获取验证码。
 *
 * 阈值直接读取强类型配置，不再解析字符串；计数与锁定状态都落在
 * {@link CaptchaCacheService} 上，因此多实例部署时使用 Redis 即可跨节点共享。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/29 17:42
 */
public class DefaultFrequencyLimitHandler implements FrequencyLimitHandler {

    private final CaptchaProperties.RateLimit limit;

    private final CaptchaCacheService cacheService;

    /**
     * 以配置中的限流阈值构造处理器，阈值在构造时固定，运行期不再变化。
     *
     * @param limit 限流配置
     * @param cacheService 计数与锁定状态使用的缓存
     */
    public DefaultFrequencyLimitHandler(CaptchaProperties.RateLimit limit, CaptchaCacheService cacheService) {
        this.limit = limit;
        this.cacheService = cacheService;
    }

    // 每分钟超过请求上限，或每分钟校验失败次数达到阈值，则锁定获取接口。
    @Override
    public Response validateGet(CaptchaVO captchaVO) {
        if (!hasClientId(captchaVO)) {
            return Response.fail(StatusEnum.API_REQ_PARAM_ERROR);
        }
        String lockKey = key(captchaVO, CaptchaEnum.CaptchaOperationType.LOCK);
        if (cacheService.exists(lockKey)) {
            return Response.fail(StatusEnum.API_REQ_LOCK_GET_ERROR);
        }
        String getKey = key(captchaVO, CaptchaEnum.CaptchaOperationType.GET);
        if (increment(getKey) > limit.getGetPerMinute()) {
            return Response.fail(StatusEnum.API_REQ_LOCK_GET_ERROR);
        }
        String failCount = cacheService.get(key(captchaVO, CaptchaEnum.CaptchaOperationType.FAIL));
        if (failCount == null) {
            return null;
        }
        if (Long.parseLong(failCount) > limit.getFailureThreshold()) {
            cacheService.set(lockKey, "1", limit.getLockDuration().toSeconds());
            return Response.fail(StatusEnum.API_REQ_LOCK_GET_ERROR);
        }
        return null;
    }

    @Override
    public Response validateCheck(CaptchaVO captchaVO) {
        if (!hasClientId(captchaVO)) {
            return Response.fail(StatusEnum.API_REQ_PARAM_ERROR);
        }
        if (increment(key(captchaVO, CaptchaEnum.CaptchaOperationType.CHECK)) > limit.getCheckPerMinute()) {
            return Response.fail(StatusEnum.API_REQ_LOCK_CHECK_ERROR);
        }
        return null;
    }

    @Override
    public Response validateVerify(CaptchaVO captchaVO) {
        if (!hasClientId(captchaVO)) {
            return Response.fail(StatusEnum.API_REQ_PARAM_ERROR);
        }
        if (increment(key(captchaVO, CaptchaEnum.CaptchaOperationType.VERIFY)) > limit.getVerifyPerMinute()) {
            return Response.fail(StatusEnum.API_REQ_LOCK_VERIFY_ERROR);
        }
        return null;
    }

    /**
     * 统计一次失败校验，用于后续锁定判定。
     *
     * @param clientUid 客户端标识
     */
    public void recordFailure(String clientUid) {
        if (StringUtil.isBlank(clientUid)) {
            return;
        }
        String failKey = KeyBuilder
                .from(CaptchaRedisKey.CAPTCHA_REQ_LIMIT, clientUid, CaptchaEnum.CaptchaOperationType.FAIL.getCode())
                .getRealKey();
        cacheService.incrementAndExpire(failKey, 1L, CaptchaConst.FAIL_COUNTER_TTL_SECONDS);
    }

    /**
     * 按客户端与操作类型构造计数键。
     *
     * @param captchaVO 验证码请求
     * @param operation 操作类型
     * @return 缓存键
     */
    private String key(CaptchaVO captchaVO, CaptchaEnum.CaptchaOperationType operation) {
        return KeyBuilder
                .from(CaptchaRedisKey.CAPTCHA_REQ_LIMIT, captchaVO.getClientUid(), operation.getCode())
                .getRealKey();
    }

    /**
     * 在当前 60 秒固定窗口内累加一次请求，窗口过期后计数自动重置。
     *
     * @param key 计数键
     * @return 累加后的计数
     */
    private long increment(String key) {
        return cacheService.incrementAndExpire(key, 1L, 60L);
    }

    /**
     * 判断请求是否携带客户端标识；缺失时无法按客户端隔离限流，调用方应拒绝请求。
     *
     * @param captchaVO 验证码请求
     * @return 标识存在时返回 {@code true}
     */
    private static boolean hasClientId(CaptchaVO captchaVO) {
        return captchaVO != null && !StringUtil.isBlank(captchaVO.getClientUid());
    }
}

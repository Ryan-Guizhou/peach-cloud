package com.peach.fileservice.service.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONException;
import com.alibaba.fastjson.TypeReference;
import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.audit.AuditContext;
import com.peach.common.util.StringUtil;
import com.peach.common.util.encrypt.EncryptConst;
import com.peach.common.util.encrypt.EncryptFactory;
import com.peach.common.util.encrypt.EncryptService;
import com.peach.config.StorageProperties;
import com.peach.enums.StorageType;
import com.peach.fileservice.config.FileDomainProperties;
import com.peach.fileservice.entity.CloudStorageInstanceDO;
import com.peach.fileservice.vo.CloudStorageInstanceVO;
import com.peach.satoken.context.SecurityContextHolder;
import com.peach.satoken.context.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Map;

/**
 * 云存储实例支持类。
 *
 * 用于处理云存储实例相关的公共转换及辅助逻辑，包括：
 *
 *
 * - 数据库实体转换为存储运行时配置
 * - 数据库实体转换为接口返回对象
 * - 存储密钥加密、解密及脱敏处理
 * - 当前操作用户信息获取
 * - 扩展配置解析
 *
 *
 * 该组件主要用于抽取云存储实例管理过程中重复代码，
 * 简化 Service 层业务逻辑。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/7/9 00:00
 */
@Component
@RequiredArgsConstructor
public class CloudStorageInstanceSupport {

    private final FileDomainProperties fileProperties;

    /**
     * 根目录由部署配置和可信机构决定，只允许设置机构目录下的相对路径。
     */
    String browserPath(String root) {
        String orgId = AuditContext.requireOrgId();
        if (StringUtil.isBlank(root) || !orgId.matches("[a-zA-Z0-9_-]+")) {
            throw new IllegalArgumentException("validation.storage.root");
        }
        try {
            Path base = Path.of(fileProperties.getBrowserRoot()).toAbsolutePath().normalize();
            Path scope = base.resolve(orgId);
            Path relative = Path.of(root);
            if (relative.getRoot() != null || root.contains(":") || root.indexOf(92) >= 0
                    || root.chars().anyMatch(Character::isISOControl)) {
                throw new IllegalArgumentException("validation.storage.root");
            }
            Path path = scope;
            if (Files.isSymbolicLink(scope)) {
                throw new IllegalArgumentException("validation.storage.root");
            }
            for (Path segment : relative) {
                String part = segment.toString();
                path = path.resolve(segment);
                if (part.equals(".") || part.equals("..") || part.isBlank() || Files.isSymbolicLink(path)) {
                    throw new IllegalArgumentException("validation.storage.root");
                }
            }
            return path.toString();
        } catch (InvalidPathException exception) {
            throw new IllegalArgumentException("validation.storage.root");
        }
    }

    /**
     * 解析存储扩展配置的字符串映射类型。
     */
    private static final TypeReference<Map<String, String>> EXTRA_MAP_TYPE = new ExtraMapTypeReference();

    /**
     * 将云存储实例数据库对象转换为运行时存储配置。
     *
     * <p>
     * 该方法用于根据数据库中保存的存储实例信息，
     * 构建存储客户端所需的运行时配置对象。
     * </p>
     *
     * <p>
     * 转换过程中会处理：
     * </p>
     *
     * <ul>
     *     <li>存储类型转换</li>
     *     <li>SecretKey 解密</li>
     *     <li>扩展参数解析</li>
     *     <li>布尔类型配置转换</li>
     * </ul>
     *
     * @param instanceDO 云存储实例数据库对象
     * @return 存储提供方运行时配置
     */
    public StorageProperties.StorageProvider toProviderConfig(CloudStorageInstanceDO instanceDO) {
        StorageProperties.StorageProvider provider = new StorageProperties.StorageProvider();
        provider.setName(instanceDO.getInstanceId());
        provider.setType(StorageType.parse(instanceDO.getStoreType()));
        provider.setEndpoint(instanceDO.getEndpoint());
        provider.setRegion(instanceDO.getRegion());
        provider.setBucketName(instanceDO.getBucketName());
        provider.setPrefix(instanceDO.getPrefix());
        provider.setAccessKey(instanceDO.getAccessKey());
        provider.setSecretKey(decryptIfNecessary(instanceDO.getSecretKey()));
        provider.setRootPath(provider.getType() == StorageType.LOCAL || provider.getType() == StorageType.NAS
                ? browserPath(instanceDO.getRootPath()) : instanceDO.getRootPath());
        provider.setDomain(instanceDO.getDomain());
        provider.setPathStyleAccess(Integer.valueOf(1).equals(instanceDO.getPathStyleAccess()));
        provider.setPublicRead(Integer.valueOf(1).equals(instanceDO.getPublicRead()));
        provider.setExtraProperties(parseExtra(instanceDO.getExtraJson()));
        return provider;
    }

    /**
     * 将云存储实例数据库对象转换为展示对象。
     *
     * <p>
     * 用于接口返回场景，将数据库实体转换为前端展示所需 VO。
     * </p>
     *
     * <p>
     * 返回过程中会生成 SecretKey 脱敏字段，
     * 避免敏感信息完整暴露。
     * </p>
     *
     * @param instanceDO 云存储实例数据库对象
     * @return 云存储实例展示对象
     */
    public CloudStorageInstanceVO toView(CloudStorageInstanceDO instanceDO) {
        CloudStorageInstanceVO result = new CloudStorageInstanceVO();
        result.setInstanceId(instanceDO.getInstanceId());
        result.setInstanceName(instanceDO.getInstanceName());
        result.setStoreType(instanceDO.getStoreType());
        result.setOrgId(instanceDO.getOrgId());
        result.setEndpoint(instanceDO.getEndpoint());
        result.setRegion(instanceDO.getRegion());
        result.setBucketName(instanceDO.getBucketName());
        result.setPrefix(instanceDO.getPrefix());
        result.setSecretKeyMasked(StringUtil.isBlank(instanceDO.getSecretKey()) ? null : "******");
        result.setRootPath(instanceDO.getRootPath());
        result.setDomain(instanceDO.getDomain());
        result.setPathStyleAccess(instanceDO.getPathStyleAccess());
        result.setPublicRead(instanceDO.getPublicRead());
        // 扩展参数可能包含供应商凭证，仅在构建服务端客户端时使用。
        result.setEnabled(instanceDO.getEnabled());
        result.setRemark(instanceDO.getRemark());
        result.setCreatedTime(instanceDO.getCreatedTime());
        result.setCreatorId(instanceDO.getCreatorId());
        result.setModifyTime(instanceDO.getModifyTime());
        result.setModifierId(instanceDO.getModifierId());
        return result;
    }

    /**
     * 加密存储密钥。
     *
     * <p>
     * 云存储访问密钥属于敏感信息，
     * 保存数据库前需要进行加密处理。
     * </p>
     *
     * @param secretKey 明文密钥
     * @return 加密后的密钥
     */
    public String encryptSecret(String secretKey) {
        if (StringUtil.isBlank(secretKey)) {
            return secretKey;
        }
        try {
            EncryptService encryptService = EncryptFactory.getEncrypt(EncryptConst.AES);
            return encryptService.encrypt(secretKey);
        } catch (Exception ex) {
            throw new RuntimeException("Failed to encrypt secret key", ex);
        }
    }

    /**
     * 获取当前操作用户 ID。
     *
     * <p>
     * 用于记录云存储实例创建、修改等操作的操作人信息。
     * 当当前请求不存在用户上下文时，返回系统默认用户。
     * </p>
     *
     * @return 当前操作用户 ID
     */
    public String currentOperator() {
        UserContext context = SecurityContextHolder.get();
        if (context == null || StringUtil.isBlank(context.getUserId())) {
            return "system";
        }
        return context.getUserId();
    }

    /**
     * 必要时解密存储密钥。
     *
     * <p>
     * 如果密钥为空，则直接返回；
     * 如果解密失败，则认为当前数据可能为历史明文数据，
     * 直接返回原始值，保证历史数据兼容。
     * </p>
     *
     * @param secretKey 存储密钥
     * @return 解密后的密钥
     */
    private String decryptIfNecessary(String secretKey) {
        if (StringUtil.isBlank(secretKey)) {
            return secretKey;
        }
        try {
            EncryptService encryptService = EncryptFactory.getEncrypt(EncryptConst.AES);
            return encryptService.decrypt(secretKey);
        } catch (Exception ex) {
            return secretKey;
        }
    }

    /**
     * 解析扩展配置。
     *
     * <p>
     * 不同类型存储可能存在额外配置参数，
     * 统一通过 JSON 保存并转换为 Map 结构。
     * </p>
     *
     * @param extraJson 扩展配置 JSON 字符串
     * @return 扩展配置集合
     */
    Map<String, String> parseExtra(String extraJson) {
        if (StringUtil.isBlank(extraJson)) {
            return Map.of();
        }
        try {
            Map<String, String> extra = JSON.parseObject(extraJson, EXTRA_MAP_TYPE);
            if (extra != null) {
                return extra;
            }
        } catch (JSONException exception) {
            throw new IllegalArgumentException(ValidationMessageKey.REQUEST_FORMAT);
        }
        throw new IllegalArgumentException(ValidationMessageKey.REQUEST_FORMAT);
    }

    /**
     * ExtraMap类型Reference。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/3/20 16:58
     */

    private static final class ExtraMapTypeReference extends TypeReference<Map<String, String>> {
    }

}

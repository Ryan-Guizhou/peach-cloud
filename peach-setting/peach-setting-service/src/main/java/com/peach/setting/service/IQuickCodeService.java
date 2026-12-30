package com.peach.setting.service;

import com.peach.common.PageResult;
import com.peach.common.PeachGroup;
import com.peach.common.constant.ValidationMessageKey;
import com.peach.setting.dto.BrandPolicyDTO;
import com.peach.setting.dto.LoginPolicyDTO;
import com.peach.setting.dto.QuickCodeDTO;
import com.peach.setting.qo.QuickCodeQO;
import com.peach.setting.vo.QuickCodeVO;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.groups.ConvertGroup;
import java.util.Map;

/**
 * 提供业务参数维护与受控读取，保持稳定编码和发布版本。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:33
 */
public interface IQuickCodeService {
    /**
     * 读取平台登录策略。
     *
     * @return 已保存的验证码开关和类型
     */
    LoginPolicyDTO loginPolicy();

    /**
     * 同一事务内修改两项策略并发布一次版本。
     *
     * @param policy 完整登录策略
     */
    void updateLoginPolicy(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid LoginPolicyDTO policy);

    /**
     * 读取平台品牌与版权策略。
     *
     * @return 已保存的品牌配置
     */
    BrandPolicyDTO brandPolicy();

    /**
     * 同一事务内修改全部品牌配置并发布一次版本。
     *
     * @param policy 完整品牌配置
     */
    void updateBrandPolicy(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid BrandPolicyDTO policy);

    /**
     * 单条查询获取允许匿名读取的登录选项。
     *
     * @return 参数编码与有效值
     */
    Map<String, String> publicLoginOptions();

    /**
     * 分页查询管理员可维护的参数，非法分页拒绝执行。
     *
     * @param query 模块和关键词条件
     * @return 参数分页视图
     */
    PageResult<QuickCodeVO> pageList(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid QuickCodeQO query);
    /**
     * 查询未删除参数，不存在时抛出业务异常。
     *
     * @param id 参数ID
     * @return 参数视图
     */
    QuickCodeVO selectById(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String id);
    /**
     * 新增有类型约束的参数，唯一冲突或发布失败传播给调用方。
     *
     * @param command 新增命令
     */
    void add(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid
            @ConvertGroup(to = PeachGroup.InsertGroup.class) QuickCodeDTO command);
    /**
     * 修改参数并发布新版本，稳定编码保持不变。
     *
     * @param command 更新命令
     */
    void update(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid
            @ConvertGroup(to = PeachGroup.UpdateGroup.class) QuickCodeDTO command);
    /**
     * 逻辑删除参数，内置安全与登录参数禁止删除。
     *
     * @param id 参数ID
     */
    void delById(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String id);
    /**
     * 按当前版本读取启用参数，不可用时抛出业务异常。
     *
     * @param code 参数编码
     * @param publicOnly 是否只允许公开读取项
     * @return 参数值，未配置当前值时使用默认值
     */
    String resolve(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String code, boolean publicOnly);
}

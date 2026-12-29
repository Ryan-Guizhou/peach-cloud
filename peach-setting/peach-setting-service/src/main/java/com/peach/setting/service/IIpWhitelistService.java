package com.peach.setting.service;

import com.peach.common.PageResult;
import com.peach.common.PeachGroup;
import com.peach.common.constant.ValidationMessageKey;
import com.peach.setting.dto.IpWhitelistDTO;
import com.peach.setting.qo.IpWhitelistQO;
import com.peach.setting.vo.IpWhitelistVO;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.groups.ConvertGroup;
import java.util.List;

/**
 * IIpWhitelist服务类。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/8/12 00:00
 */
public interface IIpWhitelistService {

    /**
     * 分页查询 IP 白名单。
     *
     * @param qo IP 白名单查询参数对象
     * @return IP 白名单分页结果对象
     */
    PageResult<IpWhitelistVO> pageList(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid IpWhitelistQO qo);

    /**
     * 根据 ID 查询 IP 白名单详情。
     *
     * @param id IP 白名单 ID
     * @return IP 白名单视图对象
     */
    IpWhitelistVO selectById(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String id);

    /**
     * 新增 IP 白名单。
     *
     * @param data IP 白名单数据对象
     */
    void save(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid
            @ConvertGroup(to = PeachGroup.InsertGroup.class) IpWhitelistDTO data);

    /**
     * 修改 IP 白名单。
     *
     * @param data IP 白名单数据对象
     */
    void update(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid
            @ConvertGroup(to = PeachGroup.UpdateGroup.class) IpWhitelistDTO data);

    /**
     * 批量删除 IP 白名单。
     *
     * @param ids IP 白名单 ID 列表
     */
    void delete(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED)
            @Size(min = 1, max = 100, message = ValidationMessageKey.BATCH_COUNT)
            List<@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
                    @Size(max = 64, message = ValidationMessageKey.FIELD_LENGTH) String> ids);

    /**
     * 预热 IP 白名单缓存。
     */
    void warmUpCache();
}

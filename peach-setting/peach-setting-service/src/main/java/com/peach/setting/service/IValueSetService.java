package com.peach.setting.service;

import com.peach.common.PageResult;
import com.peach.common.PeachGroup;
import com.peach.common.constant.ValidationMessageKey;
import com.peach.setting.dto.ValueSetDTO;
import com.peach.setting.dto.ValueSetItemDTO;
import com.peach.setting.qo.ValueSetItemQO;
import com.peach.setting.qo.ValueSetQO;
import com.peach.setting.vo.ValueSetItemVO;
import com.peach.setting.vo.ValueSetVO;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.groups.ConvertGroup;
import java.util.List;

/**
 * 维护值集及其取值项，支持按值集编码查询可选项。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/6 20:50
 */
public interface IValueSetService {

    /**
     * 独立聚合公开登录参数的保留值集编码。
     */
    String LOGIN_CONFIG_CODE = "AUTH_LOGIN_CONFIG";

    /**
     * 分页查询值集列表
     *
     * @param qo 值集查询参数对象
     * @return 值集分页结果对象
     */
    PageResult<ValueSetVO> pageList(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid ValueSetQO qo);

    /**
     * 根据ID查询值集详情
     *
     * @param id 值集ID
     * @return 值集视图对象，不存在时返回null
     */
    ValueSetVO selectById(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String id);

    /**
     * 新增值集
     *
     * @param data 值集数据对象
     */
    void save(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid
            @ConvertGroup(to = PeachGroup.InsertGroup.class) ValueSetDTO data);

    /**
     * 修改值集
     *
     * @param data 值集数据对象
     */
    void update(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid
            @ConvertGroup(to = PeachGroup.UpdateGroup.class) ValueSetDTO data);

    /**
     * 批量删除值集
     *
     * @param ids 值集ID列表
     */
    void delete(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED)
            @Size(min = 1, max = 100, message = ValidationMessageKey.BATCH_COUNT)
            List<@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
                    @Size(max = 64, message = ValidationMessageKey.FIELD_LENGTH) String> ids);

    /**
     * 分页查询值集项列表
     *
     * @param qo 值集项查询参数对象
     * @return 值集项分页结果对象
     */
    PageResult<ValueSetItemVO> itemPageList(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid ValueSetItemQO qo);

    /**
     * 根据值集编码查询值集项列表
     *
     * @param valueSetCode 值集编码
     * @return 值集项视图对象列表
     */
    List<ValueSetItemVO> itemListByValueSetCode(
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String valueSetCode);

    /**
     * 根据ID查询值集项详情
     *
     * @param id 值集项ID
     * @return 值集项视图对象，不存在时返回null
     */
    ValueSetItemVO itemSelectById(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String id);

    /**
     * 新增值集项
     *
     * @param data 值集项数据对象
     */
    void saveItem(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid
            @ConvertGroup(to = PeachGroup.InsertGroup.class) ValueSetItemDTO data);

    /**
     * 修改值集项
     *
     * @param data 值集项数据对象
     */
    void updateItem(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid
            @ConvertGroup(to = PeachGroup.UpdateGroup.class) ValueSetItemDTO data);

    /**
     * 批量删除值集项
     *
     * @param ids 值集项ID列表
     */
    void deleteItem(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED)
            @Size(min = 1, max = 100, message = ValidationMessageKey.BATCH_COUNT)
            List<@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
                    @Size(max = 64, message = ValidationMessageKey.FIELD_LENGTH) String> ids);
}

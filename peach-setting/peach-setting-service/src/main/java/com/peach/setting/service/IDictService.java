package com.peach.setting.service;

import com.peach.common.PageResult;
import com.peach.common.PeachGroup;
import com.peach.common.constant.ValidationMessageKey;
import com.peach.setting.dto.DictItemDTO;
import com.peach.setting.dto.DictTypeDTO;
import com.peach.setting.qo.DictItemQO;
import com.peach.setting.qo.DictTypeQO;
import com.peach.setting.vo.DictItemVO;
import com.peach.setting.vo.DictTypeVO;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.groups.ConvertGroup;
import java.util.List;

/**
 * 维护字典类型和字典项，提供分类查询与详情读取。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/6 20:50
 */
public interface IDictService {

    /**
     * 分页查询字典类型列表
     *
     * @param qo 字典类型查询参数对象
     * @return 字典类型分页结果对象
     */
    PageResult<DictTypeVO> typePageList(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid DictTypeQO qo);

    /**
     * 根据ID查询字典类型详情
     *
     * @param id 字典类型ID
     * @return 字典类型视图对象，不存在时返回null
     */
    DictTypeVO typeSelectById(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String id);

    /**
     * 新增字典类型
     *
     * @param data 字典类型数据对象
     */
    void saveType(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid
            @ConvertGroup(to = PeachGroup.InsertGroup.class) DictTypeDTO data);

    /**
     * 修改字典类型
     *
     * @param data 字典类型数据对象
     */
    void updateType(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid
            @ConvertGroup(to = PeachGroup.UpdateGroup.class) DictTypeDTO data);

    /**
     * 批量删除字典类型
     *
     * @param ids 字典类型ID列表
     */
    void deleteType(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED)
            @Size(min = 1, max = 100, message = ValidationMessageKey.BATCH_COUNT)
            List<@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
                    @Size(max = 64, message = ValidationMessageKey.FIELD_LENGTH) String> ids);

    /**
     * 分页查询字典项列表
     *
     * @param qo 字典项查询参数对象
     * @return 字典项分页结果对象
     */
    PageResult<DictItemVO> itemPageList(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid DictItemQO qo);

    /**
     * 根据字典编码查询字典项列表
     *
     * @param dictCode 字典编码
     * @return 字典项视图对象列表
     */
    List<DictItemVO> itemListByDictCode(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String dictCode);

    /**
     * 根据ID查询字典项详情
     *
     * @param id 字典项ID
     * @return 字典项视图对象，不存在时返回null
     */
    DictItemVO itemSelectById(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String id);

    /**
     * 新增字典项
     *
     * @param data 字典项数据对象
     */
    void saveItem(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid
            @ConvertGroup(to = PeachGroup.InsertGroup.class) DictItemDTO data);

    /**
     * 修改字典项
     *
     * @param data 字典项数据对象
     */
    void updateItem(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid
            @ConvertGroup(to = PeachGroup.UpdateGroup.class) DictItemDTO data);

    /**
     * 批量删除字典项
     *
     * @param ids 字典项ID列表
     */
    void deleteItem(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED)
            @Size(min = 1, max = 100, message = ValidationMessageKey.BATCH_COUNT)
            List<@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
                    @Size(max = 64, message = ValidationMessageKey.FIELD_LENGTH) String> ids);
}

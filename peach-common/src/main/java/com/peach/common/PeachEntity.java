package com.peach.common;


import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serial;
import lombok.Data;
import org.apache.commons.beanutils.BeanUtils;

import java.io.Serializable;
import java.lang.reflect.InvocationTargetException;
import java.util.Map;

/**
 * 可序列化的基础实体，提供按 Map 拷贝属性的能力。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 18:42
 */
@Data
public class PeachEntity implements Serializable {

    @Serial
    private static final long serialVersionUID = -4380175357452651885L;

    @Schema(description = "分页页码")
    private Integer pageNum = 1;

    @Schema(description = "分页大小")
    private Integer pageSize = 20;

    /**
     * 把 Map 中的属性复制到当前对象。
     *
     * @param source 属性来源
     * @return 处理结果
     */
    @SuppressWarnings("unchecked")
    public <T extends PeachEntity> T clone(Map<?, ?> source) {
        try {
            BeanUtils.copyProperties(this, source);
            return (T) this;
        } catch (IllegalAccessException | InvocationTargetException ex) {
            throw new IllegalStateException("Failed to clone entity properties", ex);
        }
    }

    /**
     * 创建指定类型的实例，并把当前对象的属性复制过去。
     *
     * @param c 实体类型
     * @return 处理结果
     */
    public static <T extends PeachEntity> T create(Class<T> c) {
        try {
            return c.getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException("Failed to instantiate entity", ex);
        }
    }
}

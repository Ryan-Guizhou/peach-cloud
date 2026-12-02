package com.peach.setting.dao;

import com.peach.common.PeachDao;
import com.peach.common.annoation.MybatisDao;
import com.peach.setting.entity.DictTypeDO;
import com.peach.setting.qo.DictTypeQO;
import com.peach.setting.vo.DictTypeVO;
import org.springframework.stereotype.Indexed;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 字典类型数据访问接口。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/6 20:00
 * @Description 字典类型数据访问接口
 */
@Indexed
@MybatisDao
public interface DictTypeDao extends PeachDao<DictTypeDO, DictTypeVO> {

    /**
     * 根据查询参数对象查询字典类型列表
     *
     * @param qo 字典类型查询参数对象
     * @return 字典类型视图对象列表
     */
    List<DictTypeVO> selectByQO(DictTypeQO qo);
    /**
     * 查询受信初始化的真实租户状态。
     * @param tenantId 目标真实租户业务ID
     * @return 目标租户的当前持久状态，不存在时为空
     */
    String provisioningTenantStatus(@Param("tenantId") String tenantId);

    /**
     * 幂等创建租户级业务组织类型字典，不覆盖自定义配置。
     * @param tenantId 目标真实租户业务ID
     * @param now 当前业务时间
     * @return 实际受影响的记录行数
     */
    int seedTenantDictionary(@Param("tenantId") String tenantId, @Param("now") String now);

    /**
     * 幂等登记业务组织类型项，不覆盖租户已维护的名称。
     * @param tenantId 目标真实租户业务ID
     * @param now 当前业务时间
     * @return 实际受影响的记录行数
     */
    int seedTenantDictionaryItems(@Param("tenantId") String tenantId, @Param("now") String now);

    /**
     * 幂等创建必要语言，稳定业务键冲突时保留现有配置。
     * @param tenantId 目标真实租户业务ID
     * @param now 当前业务时间
     * @return 实际受影响的记录行数
     */
    int seedTenantLanguage(@Param("tenantId") String tenantId, @Param("now") String now);

    /**
     * 核对必要字典与语言是否存在且处于启用状态。
     * @param tenantId 目标真实租户业务ID
     * @return 满足启用条件的必要配置数量
     */
    int countTenantProvisioning(@Param("tenantId") String tenantId);
}

package com.peach.setting.dao;

import com.peach.common.PeachDao;
import com.peach.common.annoation.MybatisDao;
import com.peach.setting.entity.QuickCodeDO;
import com.peach.setting.vo.QuickCodeVO;
import com.peach.setting.qo.QuickCodeQO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 读写业务参数表，查询排除逻辑删除记录。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:33
 */
@MybatisDao
public interface QuickCodeDao extends PeachDao<QuickCodeDO, QuickCodeVO> {
    /**
     * 查询未删除参数，分页由调用方控制。
     *
     * @param qo 管理查询条件
     * @return 参数视图列表
     */
    List<QuickCodeVO> selectByQO(QuickCodeQO qo);
    /**
     * 按稳定编码读取未删除参数，启用与公开读取检查由消费服务执行。
     *
     * @param code 参数编码
     * @return 参数视图，不存在时为空
     */
    QuickCodeVO selectByCode(String code);

    /**
     * 锁定待合并更新的未删除参数，避免并发部分更新互相覆盖。
     *
     * @param id 参数ID
     * @return 当前参数，不存在时为空
     */
    QuickCodeVO lockById(String id);

    /**
     * 写入合并并校验后的完整定义，允许参数值、默认值和数值边界清空。
     *
     * @param value 完整参数定义，编码及创建审计不修改
     * @return 更新记录数
     */
    int updateDefinition(QuickCodeDO value);

    /**
     * 查询当前机构中有效的系统管理员绑定。
     *
     * @param userId 当前用户
     * @param orgId 当前机构
     * @return 是否具备系统管理员身份
     */
    boolean isAdministrator(@Param("userId") String userId, @Param("orgId") String orgId);

    /**
     * 以同一数据库快照读取指定的公开参数。
     *
     * @param codes 需要读取的公开参数编码，由调用方提供唯一清单
     * @return 公开且启用的参数记录
     */
    List<QuickCodeVO> selectPublicOptions(@Param("codes") List<String> codes);

    /**
     * 以固定顺序锁定由专用入口维护的参数。
     *
     * @param codes 需要锁定的参数编码
     * @return 当前参数记录
     */
    List<QuickCodeVO> lockOptions(@Param("codes") List<String> codes);

    /**
     * 仅更新专用登录策略，允许幂等保存。
     *
     * @param value 已锁定且验证过的登录参数
     * @return 实际更新的记录数
     */
    int updateLoginOption(QuickCodeDO value);

    /**
     * 仅更新专用品牌配置，允许清空为空白展示项。
     *
     * @param value 已锁定且验证过的品牌参数
     * @return 实际更新的记录数
     */
    int updateBrandOption(QuickCodeDO value);
}

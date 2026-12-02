package com.peach.setting.dao;

import com.peach.common.PeachDao;
import com.peach.common.annoation.MybatisDao;
import com.peach.setting.entity.IpWhitelistDO;
import com.peach.setting.qo.IpWhitelistQO;
import com.peach.setting.vo.IpWhitelistVO;
import org.springframework.stereotype.Indexed;

import java.util.List;
import org.apache.ibatis.annotations.Param;

/**
 * IpWhitelist数据访问。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/8/12 00:00
 */
@Indexed
@MybatisDao
public interface IpWhitelistDao extends PeachDao<IpWhitelistDO, IpWhitelistVO> {

    /**
     * 与访问规则写入使用相同安全锁，恢复者不发布旧数据库快照。
     * @return 加锁后的安全发布范围标识
     */
    String lockPolicyPublication();

    /**
     * 只供后台恢复读取一个实际权限域的启用规则。
     * @param domainKey 实际平台或租户权限域键
     * @return 目标权限域内启用的规则列表
     */
    List<IpWhitelistVO> selectPolicyRules(@Param("domainKey") String domainKey);

    /**
     * 分页枚举真实租户域，不扫描 Redis keyspace。
     * @param after 上一批权限域键游标
     * @return 下一批实际权限域键
     */
    List<String> policyDomains(@Param("after") String after);

    /**
     * 根据查询参数对象查询 IP 白名单列表。
     *
     * @param qo IP 白名单查询参数对象
     * @return IP 白名单视图对象列表
     */
    List<IpWhitelistVO> selectByQO(IpWhitelistQO qo);

    /**
     * 查询启用的 IP 白名单列表。
     *
     * @return 启用的 IP 白名单视图对象列表
     */
    List<IpWhitelistVO> selectEnabledList();
}

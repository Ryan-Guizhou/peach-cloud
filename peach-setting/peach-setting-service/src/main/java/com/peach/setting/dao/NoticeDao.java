package com.peach.setting.dao;

import com.peach.common.PeachDao;
import com.peach.common.annoation.MybatisDao;
import com.peach.setting.entity.NoticeDO;
import com.peach.setting.qo.NoticeQO;
import com.peach.setting.vo.NoticeVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 公告数据访问接口。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/6 20:00
 */
@MybatisDao
public interface NoticeDao extends PeachDao<NoticeDO, NoticeVO> {

    /**
     * 根据查询参数对象查询公告列表
     *
     * @param qo 公告查询参数对象
     * @return 公告视图对象列表
     */
    List<NoticeVO> selectByQO(NoticeQO qo);

    /**
     * 按公告编码定位公告记录。
     *
     * @param noticeCode 公告编码
     * @return 对应公告，未找到时为空
     */
    NoticeVO selectByNoticeCode(@Param("noticeCode") String noticeCode);

    /**
     * 仅处理能唯一定位的旧公告，锁定后串行写入阅读记录。
     *
     * @param noticeCode 原公告编码
     * @return 唯一公告，编码重复时拒绝处理
     */
    NoticeVO lockLegacyNotice(@Param("noticeCode") String noticeCode);

    /**
     * 按机构和公告主键更新阅读数。
     *
     * @param orgId 公告所属机构
     * @param id 公告主键
     * @return 更新行数
     */
    int incrementLegacyCount(@Param("orgId") String orgId, @Param("id") String id);

}

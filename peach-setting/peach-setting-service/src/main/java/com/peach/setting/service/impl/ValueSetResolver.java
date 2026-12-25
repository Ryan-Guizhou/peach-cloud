package com.peach.setting.service.impl;

import com.github.pagehelper.page.PageMethod;
import com.github.pagehelper.PageInfo;
import com.peach.common.PageResult;
import com.peach.common.audit.AuditContext;
import com.peach.common.exception.BusinessException;
import com.peach.setting.dao.ValueSetDao;
import com.peach.setting.dao.NoticePublicationDao;
import com.peach.setting.entity.ValueSetDO;
import com.peach.setting.qo.ValueSetResolveQO;
import com.peach.setting.vo.SettingOptionVO;
import com.peach.setting.vo.ValueSetVO;
import com.peach.setting.service.IDictService;
import com.peach.setting.service.IValueSetService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;

/**
 * 值集按静态项、字典引用和受控动态查询解析，禁止配置任意SQL。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:48
 */
@Service
@RequiredArgsConstructor
public class ValueSetResolver {
    private final ValueSetDao dao;
    private final NoticePublicationDao options;
    private final IDictService dictionaries;
    private final IValueSetService values;

    /**
     * 按值集定义解析受控候选，动态来源必须校验当前用户与机构范围。
     * @param query 已校验的候选查询与分页条件
     * @return 当前页候选及完整候选总数
     */
    public PageResult<SettingOptionVO> resolve(ValueSetResolveQO query) {
        com.peach.setting.service.support.PlatformSettings.requirePage(query);
        ValueSetDO condition = new ValueSetDO();
        condition.setValueSetCode(query.getValueSetCode());
        var definitions = dao.select(condition);
        if (definitions.size() != 1 || !Integer.valueOf(1).equals(definitions.getFirst().getStatus())) {
            throw new BusinessException("Value set is unavailable");
        }
        ValueSetVO definition = definitions.getFirst();
        if ("DYNAMIC".equals(definition.getSourceType())) {
            String userId = AuditContext.currentUserId().orElseThrow(() -> new BusinessException("Login context is missing"));
            String orgId = AuditContext.requireOrgId();
            if (query.getOrgId() != null && !orgId.equals(query.getOrgId())) {
                throw new BusinessException("Dynamic options are outside the current organization");
            }
            if ("ORGANIZATION".equals(definition.getSourceCode())) {
                return page(options.selectBoundOrganizations(userId), query);
            }
            PageInfo<SettingOptionVO> result = PageMethod.startPage(query.getPageNum(), query.getPageSize())
                    .doSelectPageInfo(() -> {
                        if ("ROLE".equals(definition.getSourceCode())) {
                            options.selectRoleOptions(orgId, query.getKeyword());
                        } else if ("USER".equals(definition.getSourceCode())) {
                            options.selectUserOptions(orgId, query.getKeyword());
                        } else {
                            throw new BusinessException("Unsupported dynamic value source");
                        }
                    });
            return new PageResult<>(result.getList(), result.getTotal());
        }
        List<SettingOptionVO> result;
        if ("DICT".equals(definition.getSourceType())) {
            if (definition.getSourceCode() == null || definition.getSourceCode().isBlank()) {
                throw new BusinessException("Dictionary source is missing");
            }
            result = dictionaries.itemListByDictCode(definition.getSourceCode()).stream().map(item -> {
                SettingOptionVO option = new SettingOptionVO();
                option.setValue(item.getItemCode());
                option.setLabel(item.getItemValue());
                option.setMessageKey(item.getMessageKey());
                return option;
            }).toList();
        } else if ("CUSTOM".equals(definition.getSourceType())) {
            result = values.itemListByValueSetCode(definition.getValueSetCode()).stream()
                    .filter(item -> Integer.valueOf(1).equals(item.getStatus()) && Integer.valueOf(1).equals(item.getVisibleFlag()))
                    .map(item -> {
                        SettingOptionVO option = new SettingOptionVO();
                        option.setValue(item.getItemCode());
                        option.setLabel(item.getItemValue());
                        option.setMessageKey(item.getMessageKey());
                        return option;
                    }).toList();
        } else {
            throw new BusinessException("Unsupported value set source");
        }
        if (query.getKeyword() != null && !query.getKeyword().isBlank()) {
            result = result.stream().filter(item -> item.getValue().contains(query.getKeyword())
                    || (item.getLabel() != null && item.getLabel().contains(query.getKeyword()))).toList();
        }
        return page(result, query);
    }

    /**
     * 对已筛选的静态候选安全分页，超出末页时返回空集合。
     * @param rows 已完成筛选的候选列表
     * @param query 已校验的候选查询与分页条件
     * @return 分页候选与筛选后的总数
     */
    private PageResult<SettingOptionVO> page(List<SettingOptionVO> rows, ValueSetResolveQO query) {
        long offset = (long) (query.getPageNum() - 1) * query.getPageSize();
        int start = (int) Math.min(offset, rows.size());
        int end = Math.min(start + query.getPageSize(), rows.size());
        return new PageResult<>(rows.subList(start, end), (long) rows.size());
    }
}

package com.peach.setting.service;

import java.util.Map;

/**
 * 提供允许匿名读取的品牌与版权配置。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 21:08
 */
public interface IBrandConfigService {

    /**
     * 读取当前生效的品牌配置。
     * 返回全部已定义编码，未配置的项值为空字符串，便于前端直接绑定而不做空值分支。
     *
     * @return 参数编码到有效值的映射
     */
    Map<String, String> publicBrandOptions();
}

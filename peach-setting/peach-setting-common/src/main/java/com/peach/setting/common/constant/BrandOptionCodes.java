package com.peach.setting.common.constant;

import java.util.List;

/**
 * 品牌与版权配置编码。
 * 这些参数允许匿名读取，供登录页和控制台渲染标识与页脚；
 * 只存外部可访问的地址和展示文本，不存图片二进制或任何凭据。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 21:05
 */
public final class BrandOptionCodes {

    /**
     * 浅色主题下的品牌标识地址。
     */
    public static final String LOGO_URL = "BRAND_CONFIG.LOGO_URL";

    /**
     * 深色主题下的品牌标识地址；为空时回退到 {@link #LOGO_URL}。
     */
    public static final String LOGO_DARK_URL = "BRAND_CONFIG.LOGO_DARK_URL";

    /**
     * 浏览器页签图标地址。
     */
    public static final String FAVICON_URL = "BRAND_CONFIG.FAVICON_URL";

    /**
     * 页脚版权文本。
     */
    public static final String COPYRIGHT_TEXT = "BRAND_CONFIG.COPYRIGHT_TEXT";

    /**
     * 备案号等合规标识。
     */
    public static final String ICP_LICENSE = "BRAND_CONFIG.ICP_LICENSE";

    /**
     * 全部品牌参数，顺序即前端读取顺序。
     */
    public static final List<String> ALL = List.of(
            LOGO_URL, LOGO_DARK_URL, FAVICON_URL, COPYRIGHT_TEXT, ICP_LICENSE);

    private BrandOptionCodes() {
        throw new IllegalStateException("Utility class");
    }
}

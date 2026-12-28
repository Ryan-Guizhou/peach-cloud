package com.peach.log.enums;

/**
 * 汇集操作审计的模块、动作和日志级别。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/18 17:57
 */
public final class UserLogEnum {

    private UserLogEnum() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 日志枚举无法识别时使用的编码。
     */
    public static final String UNKNOWN_VALUE = "UNKNOWN";

    /**
     * 模块枚举
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/11/22 23:05
     */
    public enum Module {
        USERSERVICE("USERSERVICE", "用户服务"),
        FILESERVICE("FILESERVICE", "文件服务"),
        MONIORSERVICE("MONIORSERVICE", "监控服务"),
        SCHEDULESERVICE("SCHEDULESERVICE", "定时任务模块"),
        SYSCONFIG("SYSCONFIG", "系统配置"),
        SETTING("SETTING", "系统设置"),
        DEFAULT(UNKNOWN_VALUE, "未知"),
        GENERATOR("GENERATOR", "未知");

        private final String moduleCode;

        private final String moduleName;

        Module(String moduleCode, String moduleName) {
            this.moduleCode = moduleCode;
            this.moduleName = moduleName;
        }

        public String getModuleCode() {
            return moduleCode;
        }

        public String getModuleName() {
            return moduleName;
        }

        /**
         * 按审计模块编码查找模块定义。
         *
         * @param moduleCode 模块编码
         * @return 审计模块定义
         */
        public static Module getModuleEnumByModuleCode(String moduleCode) {
            for (Module moduleEnum : Module.values()) {
                if (moduleEnum.getModuleCode().equals(moduleCode)) {
                    return moduleEnum;
                }
            }
            return null;
        }
    }

    /**
     * 操作类型枚举
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/11/22 23:05
     */
    public enum OptType {
        DELETE("DELETE", "删除"),
        SELECT("SELECT", "查询"),
        INSERT("INSERT", "新增"),
        UPDATE("UPDATE", "更新"),
        DEFAULT(UNKNOWN_VALUE, "未知");

        private final String optTypeCode;

        private final String optTypeName;

        OptType(String optTypeCode, String optTypeName) {
            this.optTypeCode = optTypeCode;
            this.optTypeName = optTypeName;
        }

        public String getOptTypeCode() {
            return optTypeCode;
        }

        public String getOptTypeName() {
            return optTypeName;
        }

        /**
         * 按动作编码解析审计操作类型。
         *
         * @param optTypeCode 操作类型编码
         * @return 操作类型定义
         */
        public static OptType getOptTypeEnumByOptTypeCode(String optTypeCode) {
            for (OptType optTypeEnum : OptType.values()) {
                if (optTypeEnum.getOptTypeCode().equals(optTypeCode)) {
                    return optTypeEnum;
                }
            }
            return null;
        }
    }

    /**
     * 日志级别枚举
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/11/22 23:05
     */
    public enum LogLevel {
        INFO("INFO", "INFO"),
        DEBUG("DEBUG", "DEBUG"),
        WARN("WARN", "WARN"),
        ERROR("ERROR", "ERROR"),
        DEFAULT(UNKNOWN_VALUE, "未知");

        private final String logLevelCode;

        private final String logLevelName;

        LogLevel(String logLevelCode, String logLevelName) {
            this.logLevelCode = logLevelCode;
            this.logLevelName = logLevelName;
        }

        public String getLogLevelCode() {
            return logLevelCode;
        }

        public String getLogLevelName() {
            return logLevelName;
        }

        /**
         * 按日志级别编码查找审计等级。
         *
         * @param logLevelCode 日志等级编码
         * @return 日志等级定义
         */
        public static LogLevel getLogLevelEnumByLogLevelCode(String logLevelCode) {
            for (LogLevel logLevelEnum : LogLevel.values()) {
                if (logLevelEnum.getLogLevelCode().equals(logLevelCode)) {
                    return logLevelEnum;
                }
            }
            return null;
        }
    }
}

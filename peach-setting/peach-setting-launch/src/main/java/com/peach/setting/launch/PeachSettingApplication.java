package com.peach.setting.launch;

import com.peach.common.annoation.MybatisDao;
import com.peach.setting.launch.datasource.DataSourceProperties;
import com.zaxxer.hikari.HikariDataSource;
import lombok.extern.slf4j.Slf4j;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;
import java.io.IOException;

/**
 * setting 服务启动类。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/24 15:17
 */
@Slf4j
@org.springframework.transaction.annotation.EnableTransactionManagement(order = Integer.MAX_VALUE - 1)
@EnableCaching
@EnableDiscoveryClient
@EnableScheduling
@EnableAspectJAutoProxy(proxyTargetClass = true)
@EnableConfigurationProperties(DataSourceProperties.class)
@MapperScan(basePackages = {"com.peach.*.dao"}, annotationClass = MybatisDao.class, sqlSessionFactoryRef = "mybatisSession")
@SpringBootApplication(scanBasePackages = "com.peach")
public class PeachSettingApplication {

    public static void main(String[] args) {
        SpringApplication.run(PeachSettingApplication.class, args);
    }

    /**
     * 按数据源配置创建连接池，业务事务由 Spring 管理，独立 JDBC 写入保留默认提交语义。
     *
     * @param properties 数据源配置
     * @return 配置服务共用连接池
     */
    @Primary
    @Bean("dataSource")
    public DataSource dataSource(DataSourceProperties properties) {
        return new HikariDataSource(properties);
    }

    /**
     * 将配置服务和直接依赖的 Mapper XML 装配到同一数据源及事务上下文。
     *
     * @param dataSource 配置服务连接池
     * @return 使用项目 MyBatis 配置的会话工厂
     * @throws IOException Mapper 或 MyBatis 配置资源读取失败
     */
    @Primary
    @Bean("mybatisSession")
    public SqlSessionFactoryBean sqlSessionFactoryBean(@Qualifier("dataSource") DataSource dataSource) throws IOException {
        SqlSessionFactoryBean sqlSessionFactoryBean = new SqlSessionFactoryBean();
        sqlSessionFactoryBean.setDataSource(dataSource);
        sqlSessionFactoryBean.setConfigLocation(new ClassPathResource("mybatis-config.xml"));
        sqlSessionFactoryBean.setMapperLocations(
                new PathMatchingResourcePatternResolver().getResources("classpath*:com/peach/**/*.xml")
        );
        return sqlSessionFactoryBean;
    }

    @Primary
    @Bean("transactionManager")
    public PlatformTransactionManager transactionManager(@Qualifier("dataSource") DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }
}

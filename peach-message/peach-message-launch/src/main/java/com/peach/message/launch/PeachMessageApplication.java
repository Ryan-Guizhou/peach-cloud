package com.peach.message.launch;

import com.peach.common.annoation.MybatisDao;
import com.peach.message.launch.datasource.DataSourceProperties;
import com.zaxxer.hikari.HikariDataSource;
import lombok.extern.slf4j.Slf4j;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.annotation.Bean;
import java.io.IOException;

import org.springframework.context.annotation.Primary;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;


/**
 * Peach消息启动类。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/8 16:20
 */
@Slf4j
@EnableDiscoveryClient
@EnableScheduling
@SpringBootApplication(scanBasePackages = "com.peach")
@EnableConfigurationProperties(DataSourceProperties.class)
@MapperScan(basePackages = {"com.peach.*.dao"},
        annotationClass = MybatisDao.class,
        sqlSessionFactoryRef = "mybatisSession")
public class PeachMessageApplication {
    public static void main(String[] args) {
        SpringApplication.run(PeachMessageApplication.class, args);
        log.info("peach-message has been started");
    }

    @Primary
    @Bean("dataSource")
    public DataSource dataSource(DataSourceProperties properties) {
        // 禁止自动提交
        properties.setAutoCommit(false);
        return new HikariDataSource(properties);
    }

    /**
     * 初始化消息服务的 MyBatis 会话工厂。
     *
     * @param dataSource 业务数据源
     * @return 会话工厂配置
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

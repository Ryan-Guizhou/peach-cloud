package com.peach.auth.launch;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.pagehelper.PageInterceptor;
import com.peach.auth.dao.FunctionDao;
import com.peach.auth.dao.ResourceDao;
import com.peach.auth.dto.FunctionDTO;
import com.peach.auth.dto.ResourceDTO;
import com.peach.auth.qo.FunctionQO;
import com.peach.auth.qo.ResourceQO;
import com.peach.auth.service.impl.FunctionServiceImpl;
import com.peach.auth.service.impl.ResouceServceImpl;
import com.peach.auth.service.support.AdministratorProvisioner;
import com.peach.common.exception.BusinessException;
import com.peach.satoken.context.SecurityContextHolder;
import com.peach.satoken.context.UserContext;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.mockito.Mockito;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.DriverManager;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 在真实 MySQL 上验证功能树与资源的增删改、筛选、关联保护；所有写入最终回滚。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 12:00
 */
@EnabledIfEnvironmentVariable(named = "PEACH_FUNCTION_DB_SMOKE", matches = "true")
class FunctionDefinitionDatabaseTest {

    /**
     * 验证功能定义与资源写入可以整体回滚。
     */
    @Test void definitionAndResourceWorkflowRollsBack() throws Exception {
        String address = System.getenv().getOrDefault("NACOS_SERVER_ADDR", "127.0.0.1:8848");
        String namespace = System.getenv().getOrDefault("NACOS_NAMESPACE", "dba0fbb1-fe66-464e-afce-33ba45c43b2b");
        var uri = URI.create("http://" + address + "/nacos/v2/cs/config?dataId=peach-datasource.yml&group=PEACH-CLOUD&namespaceId=" + namespace);
        var response = HttpClient.newHttpClient().send(HttpRequest.newBuilder(uri).GET().build(), HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);
        var body = new ObjectMapper().readTree(response.body());
        var hikari = DatabaseTestSettings.hikari(body.path("data").asText());
        var config = new Configuration();
        var pagination = new PageInterceptor();
        var pageProperties = new Properties();
        pageProperties.setProperty("helperDialect", "mysql");
        pagination.setProperties(pageProperties);
        config.addInterceptor(pagination);
        for (String name : new String[]{"FunctionDao", "ResourceDao"}) {
            String resource = "com/peach/auth/dao/" + name + ".xml";
            try (var stream = getClass().getClassLoader().getResourceAsStream(resource)) {
                new XMLMapperBuilder(stream, config, resource, config.getSqlFragments()).parse();
            }
        }
        try (var connection = DriverManager.getConnection(hikari.get("jdbc-url").toString(),
                hikari.get("username").toString(), hikari.get("password").toString())) {
            connection.setAutoCommit(false);
            try (var session = new SqlSessionFactoryBuilder().build(config).openSession(connection)) {
                UserContext user = new UserContext();
                user.setOrgId("smoke-org"); user.setUserId("smoke");
                SecurityContextHolder.set(user);
                try {
                    // 库中已有平台功能，按本轮唯一前缀查询，回滚时只验证本轮数据。
                    String prefix = "QA" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
                    String parentCode = prefix + "1";
                    String childCode = prefix + "2";
                    var scope = new FunctionQO();
                    scope.setFuncName(prefix);
                    var sequence = new AtomicInteger();
                    var provisioner = Mockito.mock(AdministratorProvisioner.class);
                    var functions = new FunctionServiceImpl(provisioner, session.getMapper(FunctionDao.class), (type) -> prefix + sequence.incrementAndGet());
                    var resources = new ResouceServceImpl(provisioner, session.getMapper(ResourceDao.class), session.getMapper(FunctionDao.class));
                    FunctionDTO parent = new FunctionDTO();
                    parent.setFuncCode(parentCode); parent.setFuncName(prefix + " Root");
                    functions.add(parent);
                    FunctionDTO child = new FunctionDTO();
                    child.setFuncCode(childCode); child.setFuncName(prefix + " Child"); child.setParentFuncCode(parentCode);
                    functions.add(child);
                    var list = functions.pageList(scope).getList();
                    assertThat(list).hasSize(2);
                    var rootRow = list.stream().filter(row -> row.getFuncCode().equals(parentCode)).findFirst().orElseThrow();
                    var childRow = list.stream().filter(row -> row.getFuncCode().equals(childCode)).findFirst().orElseThrow();
                    assertThrows(BusinessException.class, () -> functions.delById(rootRow.getFuncId()));
                    ResourceDTO button = new ResourceDTO();
                    button.setFuncCode(childCode); button.setResourceCode("child:add");
                    button.setResourceName("Create child"); button.setResourceType("BUTTON");
                    resources.add(button);
                    ResourceQO query = new ResourceQO();
                    query.setFuncCode(childCode); query.setKeyword("Create"); query.setResourceType("BUTTON");
                    var found = resources.pageList(query);
                    assertThat(found.getTotal()).isEqualTo(1);
                    var saved = found.getList().getFirst();
                    assertThat(resources.selectById(saved.getResourceId()).getResourceCode()).isEqualTo("child:add");
                    assertThrows(BusinessException.class, () -> functions.delById(childRow.getFuncId()));
                    String authorizationId = UUID.randomUUID().toString().replace("-", "");
                    try (var insert = connection.prepareStatement("INSERT INTO PEACH_AUTH_RESOURCE (RESOURCE_ID,FUNC_CODE,RESOURCE_CODE,PARTY_CODE,ORG_ID,OP_TYPE,IS_DELETE) VALUES (?,?,'child:add','smoke-role','smoke-org','BUTTON',0)")) {
                        insert.setString(1, authorizationId);
                        insert.setString(2, childCode);
                        insert.executeUpdate();
                    }
                    session.clearCache();
                    assertThrows(BusinessException.class, () -> resources.delById(saved.getResourceId()));
                    ResourceDTO recode = new ResourceDTO();
                    recode.setResourceId(saved.getResourceId()); recode.setResourceCode("changed");
                    assertThrows(BusinessException.class, () -> resources.update(recode));
                    try (var delete = connection.prepareStatement("DELETE FROM PEACH_AUTH_RESOURCE WHERE RESOURCE_ID = ?")) {
                        delete.setString(1, authorizationId); delete.executeUpdate();
                    }
                    session.clearCache();
                    button.setResourceId(saved.getResourceId()); button.setResourceName("Updated"); resources.update(button);
                    assertThat(resources.selectById(saved.getResourceId()).getResourceName()).isEqualTo("Updated");
                    query.setFuncCode(parentCode); query.setKeyword(null);
                    assertThat(resources.pageList(query).getList()).isEmpty();
                    resources.delById(saved.getResourceId());
                    child.setFuncId(childRow.getFuncId()); child.setParentFuncCode(""); functions.update(child);
                    assertThat(functions.selectById(childRow.getFuncId()).getParentFuncCode()).isEmpty();
                    functions.delById(rootRow.getFuncId()); functions.delById(childRow.getFuncId());
                    assertThat(functions.pageList(scope).getList()).isEmpty();
                } finally {
                    connection.rollback();
                    SecurityContextHolder.clear();
                }
            }
        }
    }
}

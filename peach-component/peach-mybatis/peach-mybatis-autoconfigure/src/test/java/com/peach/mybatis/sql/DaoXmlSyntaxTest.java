package com.peach.mybatis.sql;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 校验全部 DAO XML 的结构、语句唯一性与跨库方言残留。
 * 不加载实体类也不连接数据库，只检查 XML 与 SQL 文本层面可判定的问题。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 21:55
 */
class DaoXmlSyntaxTest {

    /**
     * 工作区中所有 DAO XML 所在目录，相对于仓库根。
     */
    private static final List<String> SOURCE_ROOTS = List.of(
            "peach-auth/peach-auth-service/src/main/resources",
            "peach-auth/peach-auth-external/peach-auth-log-external/src/main/resources",
            "peach-setting/peach-setting-service/src/main/resources",
            "peach-message/peach-message-service/src/main/resources",
            "peach-fileservice/peach-fileservice-service/src/main/resources",
            "peach-scheduled/peach-scheduled-service/src/main/resources");

    /**
     * 仅 MySQL 可用、其余目标库需要 databaseId 分写的函数与语法。
     */
    private static final Map<String, String> MYSQL_ONLY_TOKENS = new LinkedHashMap<>();

    static {
        MYSQL_ONLY_TOKENS.put("LOCATE(", "使用 POSITION(x IN y) 或按 databaseId 分写");
        MYSQL_ONLY_TOKENS.put("IFNULL(", "使用 COALESCE");
        MYSQL_ONLY_TOKENS.put("DATE_FORMAT(", "按 databaseId 分写");
        MYSQL_ONLY_TOKENS.put("ON DUPLICATE KEY", "按 databaseId 分写或改为应用层幂等");
        MYSQL_ONLY_TOKENS.put("`", "去掉反引号标识符引用");
        MYSQL_ONLY_TOKENS.put("NOW()", "使用 CURRENT_TIMESTAMP");
        MYSQL_ONLY_TOKENS.put("UUID()", "按 databaseId 分写");
    }

    /**
     * 所有 XML 应可解析，同一 namespace 下的语句 id 不得重复。
     *
     * @throws Exception 解析失败
     */
    @Test
    void everyDaoXmlIsWellFormedAndUnique() throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setValidating(false);
        factory.setNamespaceAware(false);
        // 关闭外部 DTD 下载，校验期间不访问网络。
        factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        DocumentBuilder builder = factory.newDocumentBuilder();

        Map<String, Set<String>> statementsByNamespace = new LinkedHashMap<>();
        List<String> duplicates = new ArrayList<>();
        int parsed = 0;

        for (Path mapper : mapperFiles()) {
            Document document = builder.parse(mapper.toFile());
            Element root = document.getDocumentElement();
            String namespace = root.getAttribute("namespace");
            assertThat(namespace).as("namespace of %s", mapper.getFileName()).isNotBlank();

            Set<String> ids = statementsByNamespace.computeIfAbsent(namespace, key -> new TreeSet<>());
            NodeList children = root.getChildNodes();
            for (int i = 0; i < children.getLength(); i++) {
                Node node = children.item(i);
                if (node.getNodeType() != Node.ELEMENT_NODE) {
                    continue;
                }
                Element element = (Element) node;
                String tag = element.getTagName();
                if (!Set.of("insert", "update", "delete", "select").contains(tag)) {
                    continue;
                }
                String id = element.getAttribute("id");
                String databaseId = element.getAttribute("databaseId");
                assertThat(id).as("%s in %s", tag, mapper.getFileName()).isNotBlank();
                String key = id + "#" + databaseId;
                if (!ids.add(key)) {
                    duplicates.add(mapper.getFileName() + " -> " + tag + " id=" + id
                            + (databaseId.isBlank() ? "" : " databaseId=" + databaseId));
                }
            }
            parsed++;
        }

        assertThat(parsed).as("parsed mapper count").isGreaterThan(0);
        assertThat(duplicates).as("duplicate statement ids").isEmpty();
    }

    /**
     * 记录仍需 databaseId 分写的 MySQL 专有构造，作为跨库改造进度基线。
     * 该断言在方言改造完成后收紧为 0。
     *
     * @throws IOException 读取失败
     */
    @Test
    void reportRemainingMysqlOnlyConstructs() throws IOException {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String token : MYSQL_ONLY_TOKENS.keySet()) {
            int total = 0;
            for (Path mapper : mapperFiles()) {
                total += countOccurrences(Files.readString(mapper), token);
            }
            if (total > 0) {
                counts.put(token, total);
            }
        }
        counts.forEach((token, count) ->
                System.out.println("[dialect] " + token + " x" + count + " -> " + MYSQL_ONLY_TOKENS.get(token)));
        // LOCATE / IFNULL / NOW() / 反引号已标准化，不应再出现。
        assertThat(counts.getOrDefault("LOCATE(", 0)).isZero();
        assertThat(counts.getOrDefault("IFNULL(", 0)).isZero();
        assertThat(counts.getOrDefault("NOW()", 0)).isZero();
        assertThat(counts.getOrDefault("`", 0)).isZero();
    }

    /**
     * 按 databaseId 分写的语句必须覆盖全部目标库，避免某库缺少语句而在运行时抛异常。
     *
     * @throws Exception 解析失败
     */
    @Test
    void everyDatabaseIdStatementCoversAllTargets() throws Exception {
        Set<String> targets = new TreeSet<>(List.of("mysql", "postgresql", "oracle", "sqlserver"));
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setValidating(false);
        factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        DocumentBuilder builder = factory.newDocumentBuilder();

        List<String> incomplete = new ArrayList<>();
        for (Path mapper : mapperFiles()) {
            Document document = builder.parse(mapper.toFile());
            Element root = document.getDocumentElement();
            // 同一 namespace 下按 id 聚合已声明的 databaseId。
            Map<String, Set<String>> declared = new LinkedHashMap<>();
            NodeList children = root.getChildNodes();
            for (int i = 0; i < children.getLength(); i++) {
                Node node = children.item(i);
                if (node.getNodeType() != Node.ELEMENT_NODE) {
                    continue;
                }
                Element element = (Element) node;
                String tag = element.getTagName();
                if (!Set.of("insert", "update", "delete", "select").contains(tag)) {
                    continue;
                }
                String id = element.getAttribute("id");
                String databaseId = element.getAttribute("databaseId");
                declared.computeIfAbsent(id, key -> new TreeSet<>())
                        .add(databaseId.isBlank() ? "<none>" : databaseId);
            }
            declared.forEach((id, ids) -> {
                if (ids.contains("<none>")) {
                    // 未分写的语句对所有库生效，无需覆盖检查。
                    return;
                }
                if (!ids.containsAll(targets)) {
                    Set<String> missing = new TreeSet<>(targets);
                    missing.removeAll(ids);
                    incomplete.add(mapper.getFileName() + " -> " + id + " 缺少 " + missing);
                }
            });
        }

        assertThat(incomplete).as("databaseId 覆盖不完整的语句").isEmpty();
    }

    /**
     * 统计子串出现次数。
     *
     * @param text 目标文本
     * @param token 子串
     * @return 出现次数
     */
    private static int countOccurrences(String text, String token) {
        int count = 0;
        int index = text.indexOf(token);
        while (index >= 0) {
            count++;
            index = text.indexOf(token, index + token.length());
        }
        return count;
    }

    /**
     * 枚举全部 DAO XML。
     *
     * @return XML 路径列表
     * @throws IOException 遍历失败
     */
    private static List<Path> mapperFiles() throws IOException {
        Path root = repositoryRoot();
        List<Path> mappers = new ArrayList<>();
        for (String sourceRoot : SOURCE_ROOTS) {
            Path base = root.resolve(sourceRoot);
            if (!Files.isDirectory(base)) {
                continue;
            }
            try (Stream<Path> files = Files.walk(base)) {
                files.filter(path -> path.getFileName().toString().endsWith("Dao.xml"))
                        .forEach(mappers::add);
            }
        }
        return mappers;
    }

    /**
     * 定位仓库根目录，支持从模块目录或仓库根执行测试。
     *
     * @return 仓库根路径
     */
    private static Path repositoryRoot() {
        Path current = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        while (current != null) {
            if (Files.isDirectory(current.resolve("peach-dependencies"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("Repository root not found");
    }
}

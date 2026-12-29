import assert from "node:assert/strict";
import { mkdtempSync, mkdirSync, writeFileSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { join, resolve } from "node:path";
import { spawnSync } from "node:child_process";
import test from "node:test";
import { checkJava, checkJavaFindings, inspectJava, javaSourceResolver } from "../scripts/check-java.mjs";
import { checkDaoXml } from "../scripts/check-dao-xml.mjs";

const header = `/**
 * 用于验证扫描器能够识别声明与控制流的边界。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 10:00
 */`;

test("field injection is detected without treating constructor injection as a field", () => {
    const bad = `${header}\n@Service\nclass Example {\n    @Autowired\n    private RoleDao roleDao;\n}`;
    assert.ok(checkJava(bad).some(x => x.includes("field injection")));
    const good = `${header}\n@Service\nclass Example {\n    private final RoleDao roleDao;\n    @Autowired\n    Example(RoleDao roleDao) {\n        this.roleDao = roleDao;\n    }\n}`;
    assert.ok(!checkJava(good).some(x => x.includes("field injection")));
});

test("implicit interface constants require documentation", () => {
    assert.ok(checkJava(`${header}\ninterface Flags {\n    String ACTIVE = "active";\n}`).some(x => x.includes("constant ACTIVE")));
});

test("control flow checks span lines and ignore comments, strings and do-while terminators", () => {
    const bad = `${header}\nclass Example {\n    void run(boolean ready) {\n        if (\n                ready)\n            run(false);\n    }\n}`;
    assert.ok(checkJava(bad).some(x => x.includes("braces")));
    const good = `${header}\nclass Example {\n    void run(boolean ready) {\n        // if (ready) run(false);\n        String hint = "if (ready) run(false);";\n        do {\n            ready = false;\n        } while (ready);\n    }\n}`;
    assert.ok(!checkJava(good).some(x => /control-flow|braces/.test(x)));
});

test("multiline conditions containing calls are not mistaken for inline bodies", () => {
    const source = `${header}\nclass Example {\n    void run() {\n        if (valid(item.getCode())\n                && permitted()) {\n            execute();\n        }\n    }\n}`;
    assert.ok(!checkJava(source).some(x => /control-flow|braces/.test(x)));
});

test("multiline annotations retain attached javadoc and method parameters", () => {
    const source = `${header}\ninterface Contract {\n    /**\n     * 按机构读取名称。\n     * @param id 机构 ID\n     * @return 机构名称\n     */\n    @Operation(\n            summary = "读取机构",\n            responses = {@ApiResponse(responseCode = "200")}\n    )\n    String find(\n            @NotBlank(message = "Id required") String id);\n}`;
    const inspected = inspectJava(source);
    assert.equal(inspected.methods.length, 1);
    assert.equal(inspected.methods[0].name, "find");
    assert.ok(!checkJava(source).some(x => /missing javadoc|missing @param|missing @return/.test(x)));
});

test("line comments between annotations retain the type contract", () => {
    const source = `${header}\n@Component\n// Keep the existing subscription group.\n@Consumer(topic = "jobs")\nclass Consumer {}`;
    assert.ok(!checkJava(source).some(x => x.includes("missing its file header")));
});

test("method calls, lambdas and enum constructors are not declarations", () => {
    const source = `${header}\nclass Example {\n    void run() {\n        tasks.forEach(value -> {\n            System.out.println(value);\n        });\n        if (ready()) {\n            run();\n        }\n    }\n}`;
    assert.deepEqual(inspectJava(source).methods.map(x => x.name), ["run"]);
    assert.deepEqual(inspectJava(`${header}\nenum Mode {\n    ACTIVE("active") {\n    };\n}`).methods, []);
});

test("annotated overrides do not acquire local javadoc requirements", () => {
    const source = `${header}\nclass Example {\n    @Override\n    @Operation(\n            summary = "执行操作"\n    )\n    public void run() {\n        first();\n        second();\n        third();\n    }\n}`;
    assert.ok(!checkJava(source).some(x => x.includes("longer than two")));
});

test("model schema, serial metadata and DTO inheritance are checked", () => {
    const source = `${header}\nclass RoleDTO extends RoleDO {\n    private String name;\n}`;
    const errors = checkJava(source, "RoleDTO.java");
    assert.ok(errors.some(x => x.includes("DTO must not extend DO")));
    assert.ok(errors.some(x => x.includes("serialVersionUID")));
    assert.ok(errors.some(x => x.includes("field name") && x.includes("@Schema")));
    const good = `${header}\n@Schema(description = "角色命令")\nclass RoleDTO implements Serializable {\n    @Serial\n    private static final long serialVersionUID = 234567890123456789L;\n    @Schema(description = "名称")\n    private String name;\n}`;
    assert.ok(!checkJava(good, "RoleDTO.java").some(x => /serialVersionUID|@Schema|Serializable/.test(x)));
});

test("projection VO is not forced to extend a persistence DO", () => {
    const source = `${header}\n@Schema(description = "登录初始化视图")\nclass LoginInitVO implements Serializable {\n    @Serial\n    private static final long serialVersionUID = 234567890123456789L;\n}`;
    assert.ok(!checkJava(source, "LoginInitVO.java").some(x => x.includes("extend")));
});

test("physical deletes use SQL token boundaries and ignore comments and literals", () => {
    const read = `<mapper><select id="find">SELECT IS_DELETE FROM PEACH_ROLE</select></mapper>`;
    assert.ok(!checkDaoXml(read).some(x => x.includes("physical delete")));
    const comment = `<mapper><!-- DELETE FROM PEACH_ROLE --><select id="find">SELECT 'DELETE FROM' AS LABEL FROM PEACH_ROLE</select></mapper>`;
    assert.ok(!checkDaoXml(comment).some(x => x.includes("physical delete")));
    assert.ok(checkDaoXml(`<mapper><delete id='remove'>delete from PEACH_ROLE</delete></mapper>`).some(x => x.includes("physical delete")));
});

test("retention exception belongs to the delete statement and supports XML attribute syntax", () => {
    assert.ok(!checkDaoXml(`<mapper><delete timeout="30" id = 'deleteExpired'>DELETE FROM PEACH_LOG WHERE CREATED_TIME &lt; #{cutoff}</delete></mapper>`).some(x => x.includes("physical delete")));
    assert.ok(checkDaoXml(`<mapper><update id="deleteExpired">DELETE FROM PEACH_LOG</update></mapper>`).some(x => x.includes("physical delete")));
});

test("empty string checks include inline updates and transitively included fragments", () => {
    const xml = `<mapper><sql id='renameColumns'><if test="name != null and name != ''">NAME = #{name}</if></sql><update id='rename'><set><include refid='renameColumns'/></set></update></mapper>`;
    assert.ok(checkDaoXml(xml).some(x => x.includes("skips empty strings")));
    assert.ok(checkDaoXml(`<mapper><update id="rename"><if test='name != null and name != ""'>NAME = #{name}</if></update></mapper>`).some(x => x.includes("skips empty strings")));
    assert.ok(!checkDaoXml(`<mapper><select id="search"><if test="name != null and name != ''">NAME = #{name}</if></select></mapper>`).some(x => x.includes("skips empty strings")));
});

test("logical delete checks include custom IDs and local includes without accepting any mention of the column", () => {
    const base = `<sql id="allColumn">\n        IS_DELETE\n</sql>`;
    const bad = `<mapper>${base}<select id="findActive">SELECT IS_DELETE FROM PEACH_ROLE WHERE IS_DELETE = 1</select></mapper>`;
    assert.ok(checkDaoXml(bad).some(x => x.includes("findActive does not exclude")));
    const good = `<mapper>${base}<sql id="active">COALESCE(IS_DELETE, 0) = 0</sql><select id="findActive">SELECT IS_DELETE FROM PEACH_ROLE WHERE <include refid="active"/></select></mapper>`;
    assert.ok(!checkDaoXml(good).some(x => x.includes("findActive does not exclude")));
    const cycle = `<mapper>${base}<sql id="a"><include refid="b"/></sql><sql id="b"><include refid="a"/></sql><select id="findActive">SELECT IS_DELETE FROM PEACH_ROLE WHERE <include refid="a"/></select></mapper>`;
    assert.ok(checkDaoXml(cycle).some(x => x.includes("include cycle")));
});

test("dynamic where and query-only empty string guards do not trigger update diagnostics", () => {
    const xml = `<mapper><sql id="allColumn">\n        IS_DELETE\n</sql><update id="update"><set><if test="name != null">NAME = #{name}</if></set><where>COALESCE(IS_DELETE, 0) = 0<if test="name != null and name != ''">AND NAME = #{name}</if></where></update></mapper>`;
    assert.deepEqual(checkDaoXml(xml), []);
});

test("legacy binary deletion predicates are recognized without accepting deleted-only queries", () => {
    const base = `<sql id="allColumn">\n        IS_DELETE\n</sql>`;
    const good = `<mapper>${base}<select id="find"><where>(r.IS_DELETE IS NULL OR r.IS_DELETE != 1)</where></select></mapper>`;
    assert.ok(!checkDaoXml(good).some(x => x.includes("does not exclude")));
    const bad = `<mapper>${base}<select id="find">SELECT IS_DELETE FROM ROLE WHERE IS_DELETE != 0</select></mapper>`;
    assert.ok(checkDaoXml(bad).some(x => x.includes("does not exclude")));
});

test("five columns without a trailing comma are crowded but four trailing columns are valid", () => {
    assert.ok(checkDaoXml(`<mapper>\n SELECT A, B, C, D, E\n</mapper>`).some(x => x.includes("more than four")));
    assert.ok(!checkDaoXml(`<mapper>\n A, B, C, D,\n</mapper>`).some(x => x.includes("more than four")));
});

test("XML set tags and commas in SQL strings do not inflate the column count", () => {
    assert.ok(!checkDaoXml(`<mapper><update id="edit">UPDATE T <set>A=#{a}, B=#{b}, C=#{c}, D=#{d},</set> WHERE ID=#{id}</update></mapper>`).some(x => x.includes("more than four")));
    assert.ok(!checkDaoXml(`<mapper><select id="label">SELECT 'a,b,c,d,e' FROM T</select></mapper>`).some(x => x.includes("more than four")));
});

test("a deletion filter present only in a conditional branch is not mandatory", () => {
    const xml = `<mapper><sql id="allColumn">\n        IS_DELETE\n</sql><select id="find">SELECT IS_DELETE FROM ROLE <where><if test="active">IS_DELETE = 0</if></where></select></mapper>`;
    assert.ok(checkDaoXml(xml).some(x => x.includes("find does not exclude")));
});

test("nested optional conditions do not leave behind a supposedly mandatory deletion filter", () => {
    const xml = `<mapper><sql id="allColumn">\n        IS_DELETE\n</sql><select id="find">SELECT IS_DELETE FROM ROLE <where><if test="outer"><if test="inner">ID=#{id}</if>AND IS_DELETE=0</if></where></select></mapper>`;
    assert.ok(checkDaoXml(xml).some(x => x.includes("find does not exclude")));
});

test("entity result mappings are exposed for Dao return-contract review", () => {
    assert.ok(checkDaoXml(`<mapper><select id="selectById" resultType="com.peach.auth.entity.UserDO">SELECT USER_ID FROM PEACH_USER</select></mapper>`).some(x => x.includes("result mapping returns DO")));
    assert.ok(checkDaoXml(`<mapper><resultMap id="user" type="com.peach.auth.entity.UserDO"/><select id="selectById" resultMap="user">SELECT USER_ID FROM PEACH_USER</select></mapper>`).some(x => x.includes("result mapping returns DO")));
    assert.ok(!checkDaoXml(`<mapper><select id="count" resultType="java.lang.Integer">SELECT COUNT(1) FROM PEACH_USER</select></mapper>`).some(x => x.includes("result mapping")));
});

test("tree scans include nested sources while excluding build outputs", () => {
    const root = mkdtempSync(join(tmpdir(), "peach-tree-"));
    try {
        mkdirSync(join(root, "module", "src"), { recursive: true });
        mkdirSync(join(root, "target"), { recursive: true });
        writeFileSync(join(root, "module", "src", "Flags.java"), `${header}\ninterface Flags {\n    String ACTIVE = "active";\n}`);
        writeFileSync(join(root, "target", "Generated.java"), "class Generated {}");
        const result = spawnSync(process.execPath, [resolve(".agents/skills/using-peach-java-engineering/scripts/check-java.mjs"), "--audit", "--json", root, join(root, "module")], { encoding: "utf8" });
        const report = JSON.parse(result.stdout);
        assert.equal(report.files, 1);
        assert.ok(report.findings.some(x => x.file.endsWith("module/src/Flags.java")));
        assert.ok(report.findings.every(x => !x.file.includes("Generated")));
    } finally {
        rmSync(root, { recursive: true, force: true });
    }
});

test("scoped diagnostics report only the requested paths without any static baseline", () => {
    const result = spawnSync(process.execPath, [resolve(".agents/skills/using-peach-java-engineering/scripts/check-java.mjs"), "--json", "peach-common/src/main"], { encoding: "utf8" });
    assert.equal(result.status, 0, result.stderr);
    const report = JSON.parse(result.stdout);
    assert.equal(report.mode, "audit");
    assert.equal(report.resolved, undefined);
    assert.ok(report.findings.every(x => x.file.startsWith("peach-common/src/main/") && x.severity === "review"));
    assert.ok(report.files > 0);
});

test("invalid CLI options fail as invocation errors", () => {
    const result = spawnSync(process.execPath, [resolve(".agents/skills/using-peach-java-engineering/scripts/check-java.mjs"), "--unknown"], { encoding: "utf8" });
    assert.equal(result.status, 2);
    assert.match(result.stderr, /Unknown option/);
});

test("full audit CLI reports scoped findings with locations and does not compare unrelated baseline entries", () => {
    const root = mkdtempSync(join(tmpdir(), "peach-scan-"));
    try {
        mkdirSync(join(root, "src"));
        writeFileSync(join(root, "src", "Flags.java"), `${header}\ninterface Flags {\n    String ACTIVE = "active";\n}\n`);
        const result = spawnSync(process.execPath, [resolve(".agents/skills/using-peach-java-engineering/scripts/check-java.mjs"), "--audit", "--json", root], { encoding: "utf8" });
        assert.equal(result.status, 1, result.stderr);
        const report = JSON.parse(result.stdout);
        assert.equal(report.mode, "audit");
        assert.equal(report.files, 1);
        assert.ok(report.findings.some(x => x.line === 8 && x.rule === "javadoc.constant"));
        assert.ok(report.findings.every(x => !x.message.startsWith("resolved:")));
        assert.ok(!result.stdout.includes('"active"'));
    } finally {
        rmSync(root, { recursive: true, force: true });
    }
});

test("QO ancestry follows explicit imports, same-package parents and qualified names", () => {
    const sources = new Map([
        ["demo.Base", "package demo;\npublic class Base extends com.peach.common.PeachEntity {}"],
        ["demo.PageQuery", "package demo;\npublic class PageQuery extends Base {}"],
    ]);
    const check = source => checkJavaFindings(source, "ListQO.java", name => sources.get(name))
        .filter(item => item.rule === "model.qo");
    assert.equal(check("import demo.PageQuery;\nclass ListQO extends PageQuery {}").length, 0);
    assert.equal(check("class ListQO extends com.peach.common.PeachEntity {}").length, 0);
    assert.equal(check("class ListQO extends unknown.PageQuery {}").length, 1);
    assert.equal(check("import other.PeachEntity;\nclass ListQO extends PeachEntity {}").length, 1);
    sources.set("demo.Base", "package demo;\nclass Base extends PageQuery {}");
    assert.equal(check("class ListQO extends demo.PageQuery {}").length, 1);
    sources.set("demo.Base", "package demo;\nclass Base /* extends com.peach.common.PeachEntity */ {}");
    assert.equal(check("class ListQO extends demo.PageQuery {}").length, 1);
});

test("QO parent lookup rejects ambiguous source paths", () => {
    const files = ["a/src/main/java/demo/Base.java", "b/src/main/java/demo/Base.java"];
    assert.equal(javaSourceResolver(files, file => file)("demo.Base"), undefined);
    assert.equal(javaSourceResolver(files.slice(0, 1), file => file)("demo.Base"), files[0]);
});

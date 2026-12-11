import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import test from "node:test";
import { formatDaoColumns } from "../scripts/dao-column-grid.mjs";
import { validateRules } from "../scripts/validate-rules.mjs";
import { checkDaoXml } from "../scripts/check-dao-xml.mjs";
import { checkJava } from "../scripts/check-java.mjs";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");

test("rule files match the schema contract", () => {
    assert.deepEqual(validateRules(), []);
});

test("dao columns stay on the four-slot grid after a deletion", () => {
    const cells = ["ROLE_ID", "ORG_ID", "ROLE_CODE", "ROLE_NAME", "ROLE_DESC", "ROLE_SCOPE", "ROLE_TYPE", "IS_DELETE"];
    const formatted = formatDaoColumns(cells);
    const good = readFileSync(join(root, "examples/mybatis/column-grid.good.xml"), "utf8");
    assert.equal(good.trim(), `<sql id="allColumn">\n${formatted}\n</sql>`);

    const deleted = formatDaoColumns(cells.filter((cell) => cell !== "ROLE_DESC"));
    const lines = deleted.split("\n");
    assert.equal(lines.length, 2);
    for (const line of lines) {
        const starts = [];
        for (let index = 0; index < line.length; index += 1) {
            if (line[index] !== " " && (index === 0 || line[index - 1] === " ")) starts.push(index);
        }
        assert.deepEqual(starts, [8, 58, 108, 158].slice(0, starts.length));
    }
});

test("dao xml check rejects physical delete, crowded columns, and skipped empty strings", () => {
    const physical = "<mapper>\n    <delete id=\"delById\">\n        DELETE FROM PEACH_ROLE\n    </delete>\n</mapper>";
    assert.equal(checkDaoXml(physical, "RoleDao.xml").some((error) => error.includes("physical delete")), true);

    const crowded = "<mapper>\n        A, B, C, D, E,\n</mapper>";
    assert.equal(checkDaoXml(crowded, "RoleDao.xml").some((error) => error.includes("more than four")), true);

    const skipped = "<mapper><sql id=\"allColumnSet\"><if test=\"roleName != null and roleName != ''\">ROLE_NAME = #{roleName},</if></sql></mapper>";
    assert.equal(checkDaoXml(skipped, "RoleDao.xml").some((error) => error.includes("skips empty")), true);

    const retention = "<mapper><delete id=\"deleteExpired\">DELETE FROM PEACH_LOGIN_LOG</delete></mapper>";
    assert.equal(checkDaoXml(retention, "LoginLogDao.xml").some((error) => error.includes("physical delete")), false);
});

test("java check flags thin headers, short javadoc, and interface methods", () => {
    const source = [
        "/**",
        " * Foo工具类",
        " * @Author Mr Shu",
        " * @Version 1.0.0",
        " * @CreateTime 2026/3/20 16:58",
        " */",
        "public class Foo {",
        "    /**",
        "     * 返回名称。",
        "     */",
        "    public String name() {",
        "        return name;",
        "    }",
        "}",
    ].join("\n");
    const errors = checkJava(source, "Foo.java");
    assert.equal(errors.some((error) => error.includes("translates the type name")), true);
    assert.equal(errors.some((error) => error.includes("one or two line")), true);

    const contract = [
        "/**",
        " * 发号接口，数值算法才能生成长整型 ID。",
        " * @Author Mr Shu",
        " * @Version 1.0.0",
        " * @CreateTime 2026/3/20 16:58",
        " */",
        "public interface IdGenerator {",
        "    default long nextLongId() {",
        "        throw new UnsupportedOperationException(\"unsupported\");",
        "    }",
        "}",
    ].join("\n");
    assert.equal(checkJava(contract, "IdGenerator.java").some((error) => error.includes("interface method")), true);

    const constant = [
        "/**",
        " * 保存逻辑开关取值。",
        " * @Author Mr Shu",
        " * @Version 1.0.0",
        " * @CreateTime 2026/3/20 16:58",
        " */",
        "public final class Flags {",
        "    public static final Integer LOGIC_TRUE = 1;",
        "}",
    ].join("\n");
    assert.equal(checkJava(constant, "Flags.java").some((error) => error.includes("LOGIC_TRUE is missing javadoc")), true);
    const documented = constant.replace(
        "    public static final Integer LOGIC_TRUE = 1;",
        "    /**\n     * 逻辑是，数值 1。\n     */\n    public static final Integer LOGIC_TRUE = 1;",
    );
    assert.equal(checkJava(documented, "Flags.java").some((error) => error.includes("LOGIC_TRUE")), false);

    const entityField = [
        "/**",
        " * 角色命令，角色名称由 @Schema 说明。",
        " * @Author Mr Shu",
        " * @Version 1.0.0",
        " * @CreateTime 2026/3/20 16:58",
        " */",
        "public class RoleDTO {",
        "    /**",
        "     * 角色名称。",
        "     */",
        "    private String roleName;",
        "}",
    ].join("\n");
    assert.equal(checkJava(entityField, "RoleDTO.java").some((error) => error.includes("field roleName has javadoc")), true);
    assert.equal(checkJava(entityField, "RoleService.java").some((error) => error.includes("field roleName has javadoc")), false);
});

// Repository debt is checked by the scanner CLI gate, not a frozen detector-output
// snapshot. Scanner behavior, scope and exit codes have isolated regression tests.

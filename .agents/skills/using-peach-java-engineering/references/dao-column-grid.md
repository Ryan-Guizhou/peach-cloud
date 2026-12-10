# Dao 列网格

`allColumn`、`allColumnAlias`、`allColumnValue`、`itemAllColumnValue` 使用同一网格。条件片段和 SET 片段不使用它。

- 每行最多 4 个字段，按字段顺序排满后再换行。
- 行首缩进 8 个空格。四个槽位的起点是 8、58、108、158，槽宽 50。
- 除整个片段的最后一项外，每项以英文逗号结尾。
- 某一行的最后一项后面不补空格。
- 删除或新增字段后，用 `../scripts/dao-column-grid.mjs` 的 `formatDaoColumns` 按剩余字段顺序重排。每行重新排满 4 个，不保留空槽。列起点和槽宽保持不变。

正例是 `examples/mybatis/column-grid.good.xml`。从这组字段中删除 `ROLE_DESC` 后，第二行仍然是四个槽位：

```
        ROLE_ID,                                          TENANT_ID,                                        ORG_ID,                                           ROLE_CODE,
        ROLE_NAME,                                        ROLE_SCOPE,                                       ROLE_TYPE,                                        IS_DELETE
```

`RoleDao.xml` 里 `ROLE_SCOPE` 单独换行是历史排版。修改这个片段时按本网格重排，不拿它当新代码的模板。

# zkwc_tjgjj 数据脱敏平台 — 页面功能清单（细到按钮级）

> 项目：`D:\zkwc_tjgjj`（数据脱敏平台，JSP + jQuery EasyUI 前端，Spring MVC + MyBatis 后端，集成三未信安 JCE 密码卡/密码机 SDK）
> 主框架页：`WebRoot/index.jsp`（左侧导航 accordion + 顶部导航 + iframe 多 Tab 工作区，菜单按用户权限 `user.map` 动态显隐）
> 权限模型：页面级 URL 授权（`user.map['/jsp/xxx.jsp']`），无页面内按钮级权限。

---

## 0. 登录 / 框架页

| 页面 | 功能 | 按钮/交互 |
|---|---|---|
| `login.jsp`（及 login2/3、bj_login、nanjing_login 系列） | 登录 | 用户名/密码输入、登录提交；登录失败跳 `loginError*.jsp` |
| `index.jsp` 主框架 | 平台外壳 | 顶部：首页、综合报告（有权限时）、当前用户名（点击弹「修改密码」窗）、退出；Tab 区右键菜单：刷新/关闭当前/全部关闭/关闭其他/关闭右侧/关闭左侧；底部「版本信息」链接弹出版本记录窗 |

**修改密码窗（index.jsp 内嵌 `#parentWin`）**：原密码、新密码、确认密码、姓名、部门、用户组（下拉）、邮箱 → 按钮：**重置**、**确认**（前端校验密码强度，可由系统参数 `STRICT_CHECK_PASSWORD` 控制是否强制"大小写+数字+特殊字符 8-20 位"）。

---

## 1. 用户配置（左侧导航「用户配置」）

### 1.1 权限矩阵 `jsp/sys/user_group_management1.jsp`
- 用户组树 + 菜单授权表（tree + datagrid）
- 按钮：**保存**（saveMenu，保存菜单授权）、**加入**（把用户加入组）、**添加用户到组**相关表单（`add_user_to_group.jsp`：**确认**）

### 1.2 用户管理 `jsp/sys/user_management1.jsp`（用户管理列表）
- 用户 datagrid（分页、查询）
- 按钮：**增加**（addUserW，弹新增用户窗）、**删除**（delUserW）、**复制授权**（copyAuthW，复制某用户授权到其他用户）
- 新增/编辑用户窗（`user_management.jsp` 风格）：用户名、姓名、部门、用户组、邮箱、描述 → **重置**、**确认**
- 复制授权窗：**重置**、**确认**

---

## 2. 算法配置（「算法配置」）

### 2.1 算法管理 `jsp/math/math_management.jsp`
- 算法 datagrid：查询、新增、删除
- 按钮：**查询**、**新增**、**删除**、**查询常用**（常用算法筛选）

### 2.2 模板管理 `jsp/math/template.jsp`
- 脱敏模板 CRUD；按钮：**导入**（importHandler，导入模板）、**导出**（exportHandler）、**删除**、**确认**
- 模板 Excel 导入（submitFormExcel）

### 2.3 密钥管理 `jsp/math/key_management.jsp`（对接 JCE 密码卡）
- 密钥生成/管理；按钮：**历史密钥**（查看历史）、**确认**（saveSecretKey 保存密钥）、**重置**；gdth（国密）通道相关提交（submitFormgdth / submitFormnew）

### 2.4 设置参数 `jsp/math/add_params.jsp`
- 算法参数配置表单：**重置**、**确认**

### 2.5 敏感信息（正则） `plugin/regex_list.jsp`
- 敏感信息规则列表；按钮：**导入**、**导出**、**校验**（vali，正则测试）、**分析**（analyze）、**确认**、**重置**

### 2.6 敏感组合 `plugin/regex_group_list.jsp`
- 敏感字段组合规则：**保存**、**确认**

### 2.7 关系配置 `plugin/relation_list.jsp`
- 表/字段关联关系；按钮：**添加**（addHandler）、**修改**（editHandler）、**删除**（deleteHandler）、**添加组合策略**、**确认**

---

## 3. 数据配置（「数据配置」）

### 3.1 数据源 `jsp/data/source_list.jsp`（及 source_list_file / _hdfs / _sftp_file 变体）
- 数据源 datagrid（Oracle/MySQL/DB2/达梦/Hive/HDFS/SFTP 等多类型）
- 按钮：**新增**（addSource）、**测试连接**、**重置**、**确认**
- 南京/精简定制变体：`nanjing_source_list.jsp`、`jingjian_source_list.jsp`（源管理）

### 3.2 目标管理 `jsp/data/target_list.jsp`（及 _file / _hdfs / _sftp_file 变体）
- 脱敏目标库表配置；按钮：**重置**、**确认**；南京/精简变体同源管理

### 3.3 数据管理-数据查看 `jsp/data/data_manager.jsp` / `data_table.jsp` / `data_user.jsp`
- 目标库数据在线查看（只读浏览，room_view 表空间查看）

---

## 4. 敏感配置（「敏感配置」）

### 4.1 扫描策略 `jsp/conf/scan_conf.jsp`
- 扫描任务 datagrid；按钮：**查询**、**创建扫描**、**刷新**、**扫描合并**、**合并到**、**读取白名单**、**重置**、**确认**
- 扫描配置查看页 `scan_conf_view.jsp` / `scan_conf_errorinfo.jsp`：**导出**（exportExcel）、**保存样本**（saveTableSample）、**确认**
- 导入信息查看 `scan_imp_tabls_view.jsp`：**保存**、**确认**

### 4.2 脱敏申请 `jsp/conf/desensitize_task.jsp`（脱敏任务）
- 脱敏申请工单列表；按钮：**提交申请**（submitApply）、**删除**（deleteHandler）、**查询**（searchForm）、**确认**

### 4.3 手工配置 `jsp/conf/manual_scan_configuration.jsp`
- 手工建脱敏配置；按钮：**创建手工配置**、**导入**（importConfigure）、**查询**、**确认**；查看页 `manual_configuration_view.jsp`
- 新增手工扫描 `add_manual_scan.jsp`：**重置**、**确认**（saveScanTask）

### 4.4 白名单 `jsp/conf/white_list.jsp`
- 白名单列表；按钮：**同步白名单**、**导出**、**确认**；插入页 `whitelist_insertion.jsp`：**插入**、**清空表数据**、**确认**

---

## 5. 脱敏执行（「脱敏执行」→ 任务中心）

### 5.1 任务中心 `jsp/task/task_list.jsp`（核心页，76 个按钮级控件）
- 任务 datagrid（分页/多条件查询）+ 大量任务操作
- 按钮：**查询**、**创建任务**（addMigTaskW 库结构迁移任务 / addPlusTaskW 普通任务）、**删除任务**、**预处理**（预处理数据）、**刷新**、**库结构迁移**、**修改脱敏方式**、**任务拆分/合并**（splitTask / combinTask）、**敏感信息导入/导出**、**导出数据校验模版**、**表结构对比**（compareTabStructure）、**脱敏申请**（tuominApplay）、**任务分组**（savesplitTask）、**子任务合并**、**导入脱敏信息**、**导出脱敏信息**、**EXCEL 导出**、**确认**

### 5.2 任务表/列配置 `jsp/task/task_tables.jsp`（详细进度）
- 任务关联表清单；按钮：**刷新**、**导出数据校验模版**、**预处理**、**返回**、**启用**、**禁用**、**状态置反**（statusReset）、**全部启用**、**全部禁用**、**启用外键**、**禁用外键**、**新增**（addTaskW）、**任务准备**（taskPrepareW）、**任务下线**（taskOffW）、**任务中断**（taskBreakW）

### 5.3 新增/修改执行 `jsp/task/add_task.jsp` / `mod_task.jsp`
- 任务表单：源-目标关联（addSourceTargetRelation）、工作日设置（addWorkDay/clearWorkDay）、模板选择（getTemplate）；按钮：**重置**、**确认**（submitForm）

### 5.4 库结构迁移 `jsp/task/add_migration.jsp` / `mod_migration.jsp`
- 迁移任务表单：**重置**、**确认**

### 5.5 任务状态 `jsp/task/task_status.jsp`
- 状态维护：**保存**（saveStatus）

### 5.6 分区任务 `jsp/task/task_tablePartition.jsp`
- 表分区配置：**保存**

### 5.7 其他任务辅助页
- `task_columns.jsp`（列任务）、`task_table_errorinfo.jsp`（列错误信息）、`task_table_sampleinfo.jsp`（样本信息）、`task_list_errorinfo.jsp`（任务错误信息）、`task_d2d_compare_tab_info.jsp`（表结构差异，returnLevel 差异级别）、`table_examine.jsp`（脱敏数据-文件对比）、`as400_results_scan.jsp`（AS400 扫描结果）、`fileparse_list.jsp`（压缩文件扫描结果查询）、`fileprocess.jsp`（文件处理）

---

## 6. 脱敏校验（「脱敏校验」）

### 6.1 脱敏校验 `jsp/check/desensitization_check.jsp`（+ _list / _detail / _view / add_desensitization_check）
- 校验任务列表与发起；按钮：**校验**、**导出**（desensitization_check_list）、**下载数据校验模板**、**查询**、**添加**、**确认**、**返回**

---

## 7. 系统配置（「系统配置」）

| 页面 | 功能 | 按钮 |
|---|---|---|
| `jsp/sys/para_list.jsp` 全局参数 | 系统参数维护 | **全局参数导入**、**全局参数导出**、**License 导入**、**确认**、**重置** |
| `jsp/sys/dict_list.jsp` 字典管理 | 数据字典 | **系统字典导入**、**系统字典导出**、**新增**（saveDict）、**修改**（editSecDictW）、**确认**、**重置** |
| `jsp/sys/file_export.jsp` 文件导出 | 导出文件管理 | **确认**（submitForm） |
| `jsp/sys/file_import_list.jsp` 文件入库 | 文件入库管理 | 入库记录列表 |
| `jsp/sys/file_import_tables.jsp` | 入库详细进度 | 进度查看 |
| `jsp/sys/file_view.jsp` 文件查看 | 文件在线查看 | **查看**（editFile） |
| `jsp/sys/file_watermark.jsp` 文件水印 | 水印查询 | 查询 |
| `jsp/sys/ftp_task_list.jsp` FTP 任务 | 上传/下载任务 | 新增/修改（add_ftp_task、mod_ftp_task：**确认**） |
| `jsp/sys/desensitization_preview.jsp` 脱敏预览 | 脱敏效果预览 | **预览** |
| `jsp/sys/default_check.jsp` 唯约校验 | 唯一性校验 | **唯约校验** |
| `jsp/sys/execute_sql.jsp` 语句执行 | SQL 控制台 | **执行** |
| `jsp/sys/userbehavior_list.jsp` 用户行为日志 | 操作行为审计 | 查询/导出 |
| `jsp/sys/operation_history*.jsp` 操作历史 | 操作留痕 | 查询/导出 |
| `jsp/sys/operation_diff.jsp` 任务查看差异表 | 差异对比 | 查询 |
| `jsp/sys/org_list.jsp` 组织机构 | 部门维护 | 树维护 |
| `jsp/public/data_migration.jsp` 上传执行脚本 | 非结构化数据迁移 | **上传脚本**、**执行脚本** |
| `jsp/public/usage_rate.jsp` cpu/内存使用率 | 监控图表 | 刷新 |
| `jsp/public/network_throughput.jsp` 网络吞吐量 | 监控图表 | 刷新 |
| `jsp/public/disk_rate.jsp` 硬盘读写速率 | 监控图表 | 刷新 |

---

## 8. 定制功能（「定制功能」，南京/中恒华瑞定制）

| 页面 | 功能 | 按钮 |
|---|---|---|
| `jsp/newwork/dbTask.jsp` DMP 文件处理 | DMP 文件批量处理 | 新增/查询/确认 |
| `jsp/newwork/verification.jsp` DMP 文件检验 | DMP 文件校验 | **校验**、**根据路径查询**、**根据格式查询**、**浏览**、**添加处理格式**、**确认** |
| `jsp/newwork/logTask.jsp` 日志文件处理 | 日志脱敏处理 | 新增/查询/确认 |
| `jsp/newwork/logShow.jsp` 日志展示 | 处理日志查看 | 查看 |

---

## 9. 接口调用（「接口调用」→ 工单管理）

### 9.1 工单管理 `jsp/port/import_port.jsp` / `port_information.jsp`
- Excel 工单导入（`import/excel_information*.jsp` 基本信息填写）
- 按钮：**导入**（导入导数单）、**导出**（下载导数单模板）、**同步工单信息**、**发送确认信息-脱敏**、**发送确认信息-不脱敏**、**发送工单完成状态信息**、**确认**

### 9.2 任务管理 `jsp/port/add_task_list.jsp`
- 按钮：**确定**、**取消**、**返回**、**刷新**、**预处理**、**库结构迁移**、**修改脱敏方式**、**任务分组**、**子任务合并**、**导入脱敏信息**、**导出脱敏信息**、**导出数据校验模版**、**重置**、**确认**

---

## 10. 报告（首页 iframe `jsp/reports/scan_index.jsp` + 顶部「综合报告」）

### 首页 `scan_index.jsp`
- 汇总看板：模板算法使用统计、汇总报表展现、详细报表展现、用户详情操作（Tab 切换）

### 综合报告 `jsp/reports/report_tab.jsp` / `scan_report_tab.jsp`
- 报告汇总页；按钮：**查询**、**导出**、**确认**

### 明细报告
| 页面 | 内容 | 按钮 |
|---|---|---|
| `task_info.jsp` / `user_info.jsp` / `scan_task_info.jsp` | 用户/任务统计 | **导出**、**导出方式**（exportWay） |
| `task_detail.jsp` 任务详细脱敏量 | 脱敏量明细 | **导出**、**导出方式** |
| `task_list_detail.jsp` 脱敏详情展现 | 详情 | **导出** |
| `task_tables_detail.jsp` 详细进度 | 进度 | 查看 |
| `task_columns_detail.jsp` 列任务 | 列级明细 | 查看 |
| `desens_detail.jsp` 脱敏任务分类统计 | 分类统计 | **导出** |
| `method_detail.jsp` 算法模版统计 | 算法统计 | **导出**、**导出方式** |
| `zx_collect_detail.jsp` / `zx_dese_detail.jsp` 报表详细展现 | 采集/脱敏明细 | **导出**、**导出方式** |

---

## 11. Excel 导入（`jsp/import/`）
- `import_excel.jsp` / `import_excel_complex.jsp`：Excel 上传导入（基本信息 + 文件选择，**确认**提交）
- `excel_information.jsp` / `_complex.jsp`：导入基本信息填写页

---

## 附：后端结构速览
- 控制器：`src/com/zhhr/controller/`（BaseController、conf/、data/、file/、check/、clientcontrol/ 等，按模块分包）
- 业务核心：`src/com/core/`（mask 脱敏、scan 扫描、pretreatment 预处理、maskingCheck 校验、tablePartition 分区、pool 连接池、checkout 结算）
- 多数据库适配：`com/oracle、com/db2、com/dm（达梦）、com/dm、com/cirrodata、com/as400、com/bm、com/db2dpf` 等按厂商分包
- 安全组件：集成三未信安 JCE v5.3.3.26（`swxajce.jar` + `crypto.jar` + `swsds.ini`），SM4 部署见《SM4部署操作手册.md》

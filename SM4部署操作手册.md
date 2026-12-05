# SM4 加解密程序部署操作手册

## 1. 文档目的

本文档说明「三未信安 JCE SDK v5.3.3.26」环境下 SM4 加解密程序的交付物、部署位置、启动命令与验证方法，供运维与开发人员按步骤复现部署。

程序源码位于 `D:\zkwc_tjgjj\src\com\core\utils\Sm4Util.java`，其 `main` 函数完成「加密 → 输出密文 → 解密 → 比对原文」的闭环验证。

## 2. 依据资料

部署方案依据以下两份随 SDK 提供的资料确定：

1. `D:\zkwc_tjgjj\JCE_v5.3.3.26\说明.txt`：说明两个核心 jar（`swxajce_v5.3.3.26.jar`、`crypto_v5.3.3.26.jar`）必须引用，`swsds.ini` 为配置文件，`jni` 目录仅在连接密码卡时需要，`lib` 目录仅在密码机 SSL 通道时需要。
2. `D:\zkwc_tjgjj\JCE_v5.3.3.26\三未信安JCE接口用户手册v5.pdf`（下称"手册"）：
   - 手册第 2.2 节：Provider 支持静态注册与动态注册，动态注册方式为 `Security.addProvider(new SwxaProvider())`；静态注册通过修改 `java.security` 实现。
   - 手册第 3.1.1 节：无参 `SwxaProvider()` 按「crypto.jar 所在目录 → 当前目录 → 系统目录」顺序查找 `swsds.ini`。
   - 手册第 10 章"支持算法"表：SM4 支持 ECB、CBC、CFB、OFB、CTR 等模式，CBC 模式要求 IV 长度为 16 字节；表下注 1 指出 PKCS5Padding 等同于 PKCS7Padding。

## 3. 环境要求

| 项目 | 要求 | 本次实测值 |
|---|---|---|
| 目标服务器 | Linux x86_64 | Ubuntu，内核 6.8.0-151-generic |
| SSH 端口 | 2222 | OpenSSH_9.6p1 Ubuntu-3ubuntu13.20 |
| JDK | 1.8 及以上 | OpenJDK 17.0.21.1 |
| 磁盘空间 | 存放 jar 约 7 MB | `/` 分区可用 11 GB |
| 密码设备 | 硬件方案必需，纯软件方案不需要 | `192.168.201.166:8008` 不可达 |

说明：运行 `main` 函数本身不需要 JDK 之外的第三方容器。

## 4. 交付物清单

本地构建产物位于 `D:\zkwc_tjgjj\build_sm4\`，服务器部署目录为 `/opt/sm4-service/`：

| 文件 | 来源 | 用途 |
|---|---|---|
| `sm4-util.jar` | 本次编译打包 | 含 `com.core.utils.Sm4Util` 及其 `main` 函数 |
| `lib/swxajce_v5.3.3.26.jar` | SDK 解压目录 | SDK 主要实现，手册要求必须引用 |
| `lib/crypto_v5.3.3.26.jar` | SDK 解压目录 | SDK 主要实现，手册要求必须引用 |
| `swsds.ini` | SDK 解压目录 | 密码设备配置文件（硬件方案使用） |
| `run.sh` | 本次编写 | 启动脚本 |

注意：手册明确提示 SDK jar 带签名，不支持解压后重新打包，否则加载时会报签名验证失败。部署时应直接复制原始 jar，不得重新压缩。

## 5. 部署步骤

以下命令在具备 `root@127.0.0.1:2222` 免密登录权限的客户端执行；私钥为 `~/.ssh/id_ed25519`。

### 5.1 建立部署目录

```bash
ssh -i ~/.ssh/id_ed25519 -p 2222 root@127.0.0.1 \
  "mkdir -p /opt/sm4-service/lib"
```

### 5.2 上传文件

```bash
scp -i ~/.ssh/id_ed25519 -P 2222 \
  sm4-util.jar \
  root@127.0.0.1:/opt/sm4-service/

scp -i ~/.ssh/id_ed25519 -P 2222 \
  swxajce_v5.3.3.26.jar crypto_v5.3.3.26.jar \
  root@127.0.0.1:/opt/sm4-service/lib/

scp -i ~/.ssh/id_ed25519 -P 2222 \
  swsds.ini \
  root@127.0.0.1:/opt/sm4-service/

scp -i ~/.ssh/id_ed25519 -P 2222 \
  run.sh \
  root@127.0.0.1:/opt/sm4-service/

ssh -i ~/.ssh/id_ed25519 -p 2222 root@127.0.0.1 \
  "chmod +x /opt/sm4-service/run.sh"
```

### 5.3 运行

```bash
# 方式一：使用启动脚本（默认明文 hello world）
/opt/sm4-service/run.sh

# 方式二：使用启动脚本并传入自定义明文
/opt/sm4-service/run.sh "ServerDeploy2026"

# 方式三：直接执行 java 命令
cd /opt/sm4-service
java -cp "sm4-util.jar:lib/*" com.core.utils.Sm4Util "自定义明文"
```

## 6. 验证方法

执行 `run.sh` 后，程序输出四行结果。以传入 `ServerDeploy2026` 为例，本次实测输出为：

```
明文     : ServerDeploy2026
密文(HEX): 8481c72c85eedf1d66f0d05447b87f8f90c9198311ab93ec1e68f3c6d7c872ba
密文(B64): hIHHLIXu3x1m8NBUR7h/j5DJGYMRq5PsHmjzxtfIcro=
解密结果 : ServerDeploy2026
加解密测试成功
```

判定标准：当「解密结果」与「明文」完全一致，且末行显示「加解密测试成功」时，部署验证通过。

需要注意：密文值与密钥、IV、明文相关。本次使用的密钥与 IV 为 SDK demo 示例值，其中 IV 已补足为 16 字节。若更换密钥或 IV，密文会相应变化，但闭环验证结论应保持一致。

## 7. 两种实现方式的说明

`Sm4Util` 提供两套加解密方法，调用方按需选择：

| 方法 | 实现路径 | 是否依赖密码设备 | 适用场景 |
|---|---|---|---|
| `encrypt` / `decrypt` | SDK 轻量级加密 API（SM4Engine + CBCBlockCipher + PKCS7Padding） | 否 | 无密码设备的开发、测试与本次部署验证 |
| `encryptByHsm` / `decryptByHsm` | 经 `SwxaProvider` 调用密码卡/密码机 | 是 | 生产环境要求密钥不出设备的场景 |

`main` 函数默认调用前者。若切换为硬件方案，需同时满足两个条件：`swsds.ini` 指向的密码设备可达，且算法转换字符串 `SM4/CBC/PKCS5Padding` 与手册第 10 章支持的算法表一致。

## 8. 常见问题

**问题一：运行时报 `initialisation vector must be the same length as block size`。**

原因：SM4 分组长度为 16 字节，CBC 模式的 IV 必须为 16 字节。SDK demo 中的示例 IV 字符串解码后为 15 字节，直接使用会触发该异常。本程序已将其补足为 16 字节。

**问题二：运行硬件方案时报 `NetException: all HSM can not connect`。**

原因：`SwxaProvider` 初始化时连接 `swsds.ini` 中配置的密码设备失败。本次实测本机与服务器均无法连接 `192.168.201.166:8008`。处理方式是核对设备 IP、端口、网络连通性，或改用不依赖设备的纯软件方案。

**问题三：加载 jar 时报签名验证失败。**

原因：SDK jar 带签名，解压后重新打包会破坏签名。处理方式是直接复制原始 jar 文件。

## 9. 事实与推测的区分

**可验证事实**：本文档记录的 SSH 连通性、SSH 横幅、服务器系统信息、JDK 版本、文件列表、上传操作、运行命令与输出，均由本次部署过程中的实际命令返回确认；手册相关条款来自 PDF 文字提取结果，可定位到手册第 2.2、3.1.1 与第 10 章。

**未验证事项**：密码机 `192.168.201.166:8008` 本次在本机与服务器均不可达，因此硬件方案 `encryptByHsm` / `decryptByHsm` 的实际加解密效果未在本次部署中验证。

**推测与建议**：关于"生产环境应使用硬件方案"属于基于手册中密钥管理能力的建议，并非本次实测结论；是否采用取决于贵方的密钥安全管理要求。

## 10. 引用

三未信安. 《三未信安JCE接口用户手册v5》. 三未信安, 2024.

三未信安. 《说明.txt》（JCE v5.3.3.26 SDK 附带说明文件）. 三未信安, 2024.

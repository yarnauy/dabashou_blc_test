# Java SDK Demo - 合约测试集合

本项目基于 FISCO BCOS Java SDK，提供了多个智能合约的功能测试脚本。

## 编译项目

### 编译源码

```bash
# 编译项目
$ ./gradlew build

# 仅编译 Java 代码
$ ./gradlew compileJava

# 打包 JAR 文件
$ ./gradlew jar

# 格式化代码（Google Java Format）
$ ./gradlew googleJavaFormat
```

### 配置说明

使用测试脚本之前，需要配置 Java SDK，包括证书拷贝以及端口配置。

```bash
# 拷贝证书(设SDK证书位于~/fisco/nodes/127.0.0.1/sdk目录)
$ cp -r ~/fisco/nodes/127.0.0.1/sdk/* conf

# 拷贝配置文件
# 注: 默认搭建的FISCO BCOS区块链系统RPC端口是20200，若修改了该端口，请同步修改config.toml中的[network.peers]配置选项
$ cp conf/config-example.toml conf/config.toml
```

## 合约测试脚本

所有测试脚本需要在 `dist` 目录下运行，或者使用完整路径。

### 1. WasteManagerTest - 垃圾管理合约测试

测试 WasteManager 合约的主要功能，包括垃圾投放、结算、奖励等功能。

**测试功能：**
- `dispose` - 垃圾投放功能
- `settle` - 结算功能（跨合约调用 ResourceCoinManager）
- `disposeReward` - 投放奖励记录
- `propertyReward` - 资产奖励记录

**使用方法：**

```bash
# 进入 dist 目录
$ cd dist

# 运行测试
$ java -cp 'conf/:lib/*:apps/*' org.fisco.bcos.sdk.demo.contractTest.WasteManagerTest [groupId] [adminPemPath]
```

**参数说明：**
- `groupId`: 群组 ID，例如 `group0`
- `adminPemPath`: 管理员账户的 PEM 文件路径，例如 `../conf/accounts/0x7a1c069fd647bf3ff646e043b3fa7e67ecefc118.pem`

**示例：**

```bash
$ cd dist
$ java -cp 'conf/:lib/*:apps/*' org.fisco.bcos.sdk.demo.contractTest.WasteManagerTest group0 ../conf/accounts/0x7a1c069fd647bf3ff646e043b3fa7e67ecefc118.pem
```

---

### 2. ResourceCoinManagerTest - 资源币管理合约测试

测试 ResourceCoinManager 合约的账户管理和转账功能。

**测试功能：**
- `registerAccount` - 注册用户账户
- `updateAccount` - 更新用户地址
- `issueEvidence` - 铸币功能
- `transferEvidence` - 转账功能
- `withdrawEvidence` - 提现功能

**使用方法：**

```bash
# 进入 dist 目录
$ cd dist

# 运行测试
$ java -cp 'conf/:lib/*:apps/*' org.fisco.bcos.sdk.demo.contractTest.ResourceCoinManagerTest [groupId] [adminPemPath]
```

**参数说明：**
- `groupId`: 群组 ID，例如 `group0`
- `adminPemPath`: 管理员账户的 PEM 文件路径

**示例：**

```bash
$ cd dist
$ java -cp 'conf/:lib/*:apps/*' org.fisco.bcos.sdk.demo.contractTest.ResourceCoinManagerTest group0 ../conf/accounts/0x7a1c069fd647bf3ff646e043b3fa7e67ecefc118.pem
```

---

### 3. ContractManagerTest - 合同管理合约测试

测试 ContractManager 合约的合同创建、推进和签署功能。

**测试功能：**
- `initContract` - 初始化合同
- `advanceContract` - 推进合同
- `signContract` - 签署合同（支持多个签署者）

**使用方法：**

```bash
# 进入 dist 目录
$ cd dist

# 运行测试
$ java -cp 'conf/:lib/*:apps/*' org.fisco.bcos.sdk.demo.contractTest.ContractManagerTest [groupId] [adminPemPath]
```

**参数说明：**
- `groupId`: 群组 ID，例如 `group0`
- `adminPemPath`: 管理员账户的 PEM 文件路径

**示例：**

```bash
$ cd dist
$ java -cp 'conf/:lib/*:apps/*' org.fisco.bcos.sdk.demo.contractTest.ContractManagerTest group0 ../conf/accounts/0x7a1c069fd647bf3ff646e043b3fa7e67ecefc118.pem
```

---

### 4. EvidenceManagerTest - 证据管理合约测试

测试 EvidenceManager 合约的证据创建、审批和验证功能。

**测试功能：**
- `createEvidence` - 创建证据（支持单签模式和多签模式）
- `approveEvidence` - 审批证据（多签模式）
- `verifyEvidence` - 验证证据（包括正确hash、错误hash、不存在证据等场景）

**使用方法：**

```bash
# 进入 dist 目录
$ cd dist

# 运行测试
$ java -cp 'conf/:lib/*:apps/*' org.fisco.bcos.sdk.demo.contractTest.EvidenceManagerTest [groupId] [adminPemPath]
```

**参数说明：**
- `groupId`: 群组 ID，例如 `group0`
- `adminPemPath`: 管理员账户的 PEM 文件路径

**示例：**

```bash
$ cd dist
$ java -cp 'conf/:lib/*:apps/*' org.fisco.bcos.sdk.demo.contractTest.EvidenceManagerTest group0 ../conf/accounts/0x7a1c069fd647bf3ff646e043b3fa7e67ecefc118.pem
```

---

## 测试脚本特点

- **完整测试流程**：每个测试脚本都包含从部署到功能验证的完整流程
- **数据验证**：每个操作后都会验证结果，确保功能正确性
- **跨合约调用**：支持测试跨合约调用场景（如 WasteManager 调用 ResourceCoinManager）
- **错误处理**：包含异常处理和状态检查
- **详细输出**：提供详细的测试过程和结果输出

## 注意事项

1. **运行目录**：所有测试脚本需要在 `dist` 目录下运行，使用相对路径 `conf/:lib/*:apps/*`
2. **账户文件**：确保 PEM 文件路径正确，且文件存在
3. **群组配置**：确保 `groupId` 对应的群组已正确配置并运行
4. **依赖关系**：某些合约测试需要先部署依赖合约（如 WasteManager 依赖 ResourceCoinManager）

## License

![license](https://img.shields.io/badge/license-Apache%20v2-blue.svg)

本项目的开源协议为 [Apache License 2.0](LICENSE)。

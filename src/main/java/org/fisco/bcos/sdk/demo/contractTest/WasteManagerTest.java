package org.fisco.bcos.sdk.demo.contractTest;

import java.io.IOException;
import java.math.BigInteger;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import org.example.dabashou_spring_demo.contracts.ResourceCoinManager;
import org.example.dabashou_spring_demo.contracts.WasteManager;
import org.fisco.bcos.sdk.v3.BcosSDK;
import org.fisco.bcos.sdk.v3.client.Client;
import org.fisco.bcos.sdk.v3.client.protocol.response.BlockNumber;
import org.fisco.bcos.sdk.v3.crypto.CryptoSuite;
import org.fisco.bcos.sdk.v3.crypto.keypair.CryptoKeyPair;
import org.fisco.bcos.sdk.v3.model.ConstantConfig;
import org.fisco.bcos.sdk.v3.model.TransactionReceipt;
import org.fisco.bcos.sdk.v3.transaction.model.exception.ContractException;

public class WasteManagerTest {
    private static Client client;

    public static void Usage() {
        System.out.println(" Usage:");
        System.out.println("===== WasteManager.sol test===========");
        System.out.println(
                " \t java -cp 'conf/:lib/*:apps/*' org.fisco.bcos.sdk.demo.contractTest.WasteManagerTest [groupId] [adminPemPath].");
    }

  
    public static void main(String[] args)
            throws ContractException, IOException, InterruptedException {
        try {
            String configFileName = ConstantConfig.CONFIG_FILE_NAME;
            URL configUrl =
                    WasteManagerTest.class.getClassLoader().getResource(configFileName);
            if (configUrl == null) {
                throw new IOException("The configFile " + configFileName + " doesn't exist!");
            }

            if (args.length < 2) {
                Usage();
                return;
            }
            String groupId = args[0];
            String adminPemPath = args[1];

            String configFile = configUrl.getPath();
            BcosSDK sdk = BcosSDK.build(configFile);
            client = sdk.getClient(groupId);

            BlockNumber blockNumber = client.getBlockNumber();
            System.out.println("Current BlockNumber : " + blockNumber.getBlockNumber());

            CryptoSuite cryptoSuite = new CryptoSuite(client.getCryptoType());
            cryptoSuite.loadAccount("pem", adminPemPath, "");
            CryptoKeyPair admin = cryptoSuite.getCryptoKeyPair();
            
            // 生成奖励账户
            CryptoKeyPair rewardAccount = cryptoSuite.generateRandomKeyPair();
            
            System.out.println("Admin Account: " + admin.getAddress());
            System.out.println("Reward Account: " + rewardAccount.getAddress());
            System.out.println("---------------------------------------");

            // 设置管理员为当前使用的账户
            client.getCryptoSuite().setCryptoKeyPair(admin);
            
            // 1. 先部署 ResourceCoinManager
            System.out.println("Deploying ResourceCoinManager...");
            ResourceCoinManager resourceCoinManager = ResourceCoinManager.deploy(
                    client, admin, rewardAccount.getAddress());
            System.out.println("ResourceCoinManager deployed successfully.");
            System.out.println("ResourceCoinManager Address: " + resourceCoinManager.getContractAddress());
            System.out.println("---------------------------------------");

            // 2. 部署 WasteManager
            System.out.println("Deploying WasteManager...");
            WasteManager wasteManager = WasteManager.deploy(
                    client, 
                    admin, 
                    resourceCoinManager.getContractAddress(), 
                    rewardAccount.getAddress());
            System.out.println("WasteManager deployed successfully.");
            System.out.println("WasteManager Address: " + wasteManager.getContractAddress());
            System.out.println("---------------------------------------");

            // 3. 测试 dispose 功能
            System.out.println("Testing dispose function...");
            
            // 构造测试数据
            long currentTimestamp = System.currentTimeMillis() / 1000; // 当前时间戳（秒）
            String orderID = "ORDER_" + System.currentTimeMillis();
            String userID = "USER_001";
            String deviceID = "DEVICE_001";
            String binID = "BIN_001";
            String courtID = "COURT_001";
            
            // 构造 hash 值（32字节）
            byte[] imagesHash = "images_hash_test_data_123456789012".getBytes(StandardCharsets.UTF_8);
            if (imagesHash.length > 32) {
                byte[] truncated = new byte[32];
                System.arraycopy(imagesHash, 0, truncated, 0, 32);
                imagesHash = truncated;
            } else if (imagesHash.length < 32) {
                byte[] padded = new byte[32];
                System.arraycopy(imagesHash, 0, padded, 0, imagesHash.length);
                imagesHash = padded;
            }
            
            byte[] creditParamsHash = "credit_params_hash_test_data_123456".getBytes(StandardCharsets.UTF_8);
            if (creditParamsHash.length > 32) {
                byte[] truncated = new byte[32];
                System.arraycopy(creditParamsHash, 0, truncated, 0, 32);
                creditParamsHash = truncated;
            } else if (creditParamsHash.length < 32) {
                byte[] padded = new byte[32];
                System.arraycopy(creditParamsHash, 0, padded, 0, creditParamsHash.length);
                creditParamsHash = padded;
            }
            
            BigInteger price = BigInteger.valueOf(1000);
            BigInteger reward = BigInteger.valueOf(100);
            String wasteType = "PLASTIC";
            BigInteger quantity = BigInteger.valueOf(10);
            BigInteger score = BigInteger.valueOf(85);
            BigInteger resourceCoin = BigInteger.valueOf(50);
            String receiverAddress = rewardAccount.getAddress();
            
            // 创建 DisposeItem
            WasteManager.DisposeItem disposeItem = new WasteManager.DisposeItem(
                    BigInteger.valueOf(currentTimestamp),
                    orderID,
                    userID,
                    deviceID,
                    binID,
                    courtID,
                    imagesHash,
                    creditParamsHash,
                    price,
                    reward,
                    wasteType,
                    quantity,
                    score,
                    resourceCoin,
                    receiverAddress
            );
            
            System.out.println("DisposeItem created:");
            System.out.println("  orderID: " + orderID);
            System.out.println("  userID: " + userID);
            System.out.println("  timestamp: " + currentTimestamp);
            System.out.println("  wasteType: " + wasteType);
            System.out.println("  quantity: " + quantity);
            System.out.println("  resourceCoin: " + resourceCoin);
            System.out.println("  receiverAddress: " + receiverAddress);
            System.out.println("---------------------------------------");
            
            // 调用 dispose 方法
            TransactionReceipt disposeReceipt = wasteManager.dispose(disposeItem);
            System.out.println("Dispose transaction sent.");
            System.out.println("Tx status: " + disposeReceipt.isStatusOK());
            System.out.println("TX hash: " + disposeReceipt.getTransactionHash());
            
            if (disposeReceipt.isStatusOK()) {
                System.out.println("Dispose transaction succeeded!");
            } else {
                System.out.println("Dispose transaction failed!");
                System.out.println("Status: " + disposeReceipt.getStatus());
                System.out.println("Message: " + disposeReceipt.getMessage());
                System.out.println("Output: " + disposeReceipt.getOutput());
            }
            System.out.println("---------------------------------------");
            
            // 4. 验证数据：查询刚才插入的 dispose 记录
            System.out.println("Querying dispose record by orderID: " + orderID);
            try {
                WasteManager.DisposeItem queriedItem = wasteManager.getDispose(orderID);
                System.out.println("Query succeeded!");
                System.out.println("Queried DisposeItem:");
                System.out.println("  orderID: " + queriedItem.orderID);
                System.out.println("  userID: " + queriedItem.userID);
                System.out.println("  timestamp: " + queriedItem.timestamp);
                System.out.println("  wasteType: " + queriedItem.wasteType);
                System.out.println("  quantity: " + queriedItem.quantity);
                System.out.println("  resourceCoin: " + queriedItem.resourceCoin);
                System.out.println("  receiverAddress: " + queriedItem.receiverAddress);
                
                // 验证数据是否一致
                if (orderID.equals(queriedItem.orderID) && 
                    userID.equals(queriedItem.userID) &&
                    wasteType.equals(queriedItem.wasteType) &&
                    quantity.equals(queriedItem.quantity)) {
                    System.out.println("Data verification: PASSED");
                } else {
                    System.out.println("Data verification: FAILED");
                }
            } catch (ContractException e) {
                System.out.println("Query failed: " + e.getMessage());
                e.printStackTrace();
            }
            System.out.println("---------------------------------------");

            // 5. 测试 settle - 结算功能（跨合约调用）
            System.out.println("Testing settle function (cross-contract call)...");
            
            // 生成接收账户
            CryptoKeyPair receiver = cryptoSuite.generateRandomKeyPair();
            System.out.println("Receiver Account: " + receiver.getAddress());
            
            // 先给 rewardAccount 充值（通过 ResourceCoinManager）
            BigInteger settleAmount = BigInteger.valueOf(5000);
            String issueOrderID = "ISSUE_SETTLE_" + System.currentTimeMillis();
            System.out.println("Issuing " + settleAmount + " coins to rewardAccount for settle test...");
            
            ResourceCoinManager.IssueItem issueItem = new ResourceCoinManager.IssueItem(
                    issueOrderID, rewardAccount.getAddress(), settleAmount);
            TransactionReceipt issueReceipt = resourceCoinManager.issueEvidence(issueItem);
            System.out.println("Issue Tx status: " + issueReceipt.isStatusOK());
            
            if (issueReceipt.isStatusOK()) {
                BigInteger rewardBalanceBefore = resourceCoinManager.balanceOf(rewardAccount.getAddress());
                BigInteger receiverBalanceBefore = resourceCoinManager.balanceOf(receiver.getAddress());
                System.out.println("RewardAccount balance before settle: " + rewardBalanceBefore);
                System.out.println("Receiver balance before settle: " + receiverBalanceBefore);
                
                // 调用 settle 方法
                long settleTimestamp = System.currentTimeMillis() / 1000;
                BigInteger settleTransferAmount = BigInteger.valueOf(2000);
                String settleOrderID = "SETTLE_ORDER_" + System.currentTimeMillis();
                String targetOrderID = "TARGET_ORDER_" + System.currentTimeMillis();
                
                System.out.println("Settling:");
                System.out.println("  targetOrderID: " + targetOrderID);
                System.out.println("  orderID: " + settleOrderID);
                System.out.println("  toAddress: " + receiver.getAddress());
                System.out.println("  amount: " + settleTransferAmount);
                System.out.println("---------------------------------------");
                
                TransactionReceipt settleReceipt = wasteManager.settle(
                        BigInteger.valueOf(settleTimestamp),
                        targetOrderID,
                        settleOrderID,
                        receiver.getAddress(),
                        settleTransferAmount);
                System.out.println("Settle Tx status: " + settleReceipt.isStatusOK());
                System.out.println("TX hash: " + settleReceipt.getTransactionHash());
                
                if (settleReceipt.isStatusOK()) {
                    // 验证余额变化
                    BigInteger rewardBalanceAfter = resourceCoinManager.balanceOf(rewardAccount.getAddress());
                    BigInteger receiverBalanceAfter = resourceCoinManager.balanceOf(receiver.getAddress());
                    System.out.println("RewardAccount balance after settle: " + rewardBalanceAfter);
                    System.out.println("Receiver balance after settle: " + receiverBalanceAfter);
                    
                    BigInteger expectedRewardBalance = rewardBalanceBefore.subtract(settleTransferAmount);
                    BigInteger expectedReceiverBalance = receiverBalanceBefore.add(settleTransferAmount);
                    
                    if (rewardBalanceAfter.equals(expectedRewardBalance) 
                            && receiverBalanceAfter.equals(expectedReceiverBalance)) {
                        System.out.println("settle verification: PASSED");
                    } else {
                        System.out.println("settle verification: FAILED");
                        System.out.println("Expected rewardAccount: " + expectedRewardBalance + ", got: " + rewardBalanceAfter);
                        System.out.println("Expected receiver: " + expectedReceiverBalance + ", got: " + receiverBalanceAfter);
                    }
                } else {
                    System.out.println("Settle transaction failed!");
                    System.out.println("Status: " + settleReceipt.getStatus());
                    System.out.println("Message: " + settleReceipt.getMessage());
                }
            }
            System.out.println("---------------------------------------");

            // 6. 测试 disposeReward - 投放奖励
            System.out.println("Testing disposeReward function...");
            
            long disposeRewardTimestamp = System.currentTimeMillis() / 1000;
            String disposeRewardOrderID = "DISPOSE_REWARD_" + System.currentTimeMillis();
            
            WasteManager.DisposeRewardItem disposeRewardItem = new WasteManager.DisposeRewardItem(
                    String.valueOf(disposeRewardTimestamp),
                    disposeRewardOrderID,
                    "PLASTIC",
                    BigInteger.valueOf(100),  // amount
                    BigInteger.valueOf(10),   // price
                    BigInteger.valueOf(50),   // accruedReward
                    BigInteger.valueOf(5),    // deductedReward
                    BigInteger.valueOf(45),   // actualReward
                    "Dispose reward test"
            );
            
            System.out.println("DisposeRewardItem created:");
            System.out.println("  orderID: " + disposeRewardOrderID);
            System.out.println("  category: PLASTIC");
            System.out.println("  amount: 100");
            System.out.println("  actualReward: 45");
            System.out.println("---------------------------------------");
            
            TransactionReceipt disposeRewardReceipt = wasteManager.disposeReward(disposeRewardItem);
            System.out.println("DisposeReward Tx status: " + disposeRewardReceipt.isStatusOK());
            System.out.println("TX hash: " + disposeRewardReceipt.getTransactionHash());
            
            if (disposeRewardReceipt.isStatusOK()) {
                // 验证数据
                try {
                    WasteManager.DisposeRewardItem queriedDisposeReward = 
                            wasteManager.getDisposeRewardByOrderID(disposeRewardOrderID);
                    System.out.println("Queried DisposeRewardItem:");
                    System.out.println("  orderID: " + queriedDisposeReward.orderID);
                    System.out.println("  category: " + queriedDisposeReward.category);
                    System.out.println("  amount: " + queriedDisposeReward.amount);
                    System.out.println("  actualReward: " + queriedDisposeReward.actualReward);
                    
                    if (disposeRewardOrderID.equals(queriedDisposeReward.orderID)
                            && "PLASTIC".equals(queriedDisposeReward.category)
                            && queriedDisposeReward.amount.equals(BigInteger.valueOf(100))
                            && queriedDisposeReward.actualReward.equals(BigInteger.valueOf(45))) {
                        System.out.println("disposeReward verification: PASSED");
                    } else {
                        System.out.println("disposeReward verification: FAILED");
                    }
                } catch (ContractException e) {
                    System.out.println("Query disposeReward failed: " + e.getMessage());
                }
            }
            System.out.println("---------------------------------------");

            // 7. 测试 propertyReward - 资产奖励
            System.out.println("Testing propertyReward function...");
            
            long propertyRewardTimestamp = System.currentTimeMillis() / 1000;
            String propertyRewardOrderID = "PROPERTY_REWARD_" + System.currentTimeMillis();
            
            WasteManager.PropertyRewardItem propertyRewardItem = new WasteManager.PropertyRewardItem(
                    String.valueOf(propertyRewardTimestamp),
                    propertyRewardOrderID,
                    "COURT_001",
                    BigInteger.valueOf(50),   // houseHoldNum
                    BigInteger.valueOf(90),   // score
                    BigInteger.valueOf(10),   // unit
                    BigInteger.valueOf(2),    // ratio
                    BigInteger.valueOf(900),  // amount
                    "Property reward test"
            );
            
            System.out.println("PropertyRewardItem created:");
            System.out.println("  orderID: " + propertyRewardOrderID);
            System.out.println("  courtID: COURT_001");
            System.out.println("  houseHoldNum: 50");
            System.out.println("  score: 90");
            System.out.println("  amount: 900");
            System.out.println("---------------------------------------");
            
            TransactionReceipt propertyRewardReceipt = wasteManager.propertyReward(propertyRewardItem);
            System.out.println("PropertyReward Tx status: " + propertyRewardReceipt.isStatusOK());
            System.out.println("TX hash: " + propertyRewardReceipt.getTransactionHash());
            
            if (propertyRewardReceipt.isStatusOK()) {
                // 验证数据
                try {
                    WasteManager.PropertyRewardItem queriedPropertyReward = 
                            wasteManager.getPropertyRewardByOrderID(propertyRewardOrderID);
                    System.out.println("Queried PropertyRewardItem:");
                    System.out.println("  orderID: " + queriedPropertyReward.orderID);
                    System.out.println("  courtID: " + queriedPropertyReward.courtID);
                    System.out.println("  houseHoldNum: " + queriedPropertyReward.houseHoldNum);
                    System.out.println("  score: " + queriedPropertyReward.score);
                    System.out.println("  amount: " + queriedPropertyReward.amount);
                    
                    if (propertyRewardOrderID.equals(queriedPropertyReward.orderID)
                            && "COURT_001".equals(queriedPropertyReward.courtID)
                            && queriedPropertyReward.houseHoldNum.equals(BigInteger.valueOf(50))
                            && queriedPropertyReward.score.equals(BigInteger.valueOf(90))
                            && queriedPropertyReward.amount.equals(BigInteger.valueOf(900))) {
                        System.out.println("propertyReward verification: PASSED");
                    } else {
                        System.out.println("propertyReward verification: FAILED");
                    }
                } catch (ContractException e) {
                    System.out.println("Query propertyReward failed: " + e.getMessage());
                }
            }
            System.out.println("---------------------------------------");
            
            blockNumber = client.getBlockNumber();
            System.out.println("Current BlockNumber : " + blockNumber.getBlockNumber());

            System.exit(0);
        } catch (Exception e) {
            e.printStackTrace();
            System.exit(0);
        }
    }
}


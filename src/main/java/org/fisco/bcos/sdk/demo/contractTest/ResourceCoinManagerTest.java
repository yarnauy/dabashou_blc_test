package org.fisco.bcos.sdk.demo.contractTest;

import java.io.IOException;
import java.math.BigInteger;
import java.net.URL;
import org.example.dabashou_spring_demo.contracts.ResourceCoinManager;
import org.fisco.bcos.sdk.v3.BcosSDK;
import org.fisco.bcos.sdk.v3.client.Client;
import org.fisco.bcos.sdk.v3.client.protocol.response.BlockNumber;
import org.fisco.bcos.sdk.v3.crypto.CryptoSuite;
import org.fisco.bcos.sdk.v3.crypto.keypair.CryptoKeyPair;
import org.fisco.bcos.sdk.v3.model.ConstantConfig;
import org.fisco.bcos.sdk.v3.model.TransactionReceipt;
import org.fisco.bcos.sdk.v3.transaction.model.exception.ContractException;

public class ResourceCoinManagerTest {
    private static Client client;

    public static void Usage() {
        System.out.println(" Usage:");
        System.out.println("===== ResourceCoinManager.sol test===========");
        System.out.println(
                " \t java -cp 'conf/:lib/*:apps/*' org.fisco.bcos.sdk.demo.contractTest.ResourceCoinManagerTest [groupId] [adminPemPath].");
    }

    public static void main(String[] args)
            throws ContractException, IOException, InterruptedException {
        try {
            String configFileName = ConstantConfig.CONFIG_FILE_NAME;
            URL configUrl =
                    ResourceCoinManagerTest.class.getClassLoader().getResource(configFileName);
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

            // 生成测试用户账户
            CryptoKeyPair user1 = cryptoSuite.generateRandomKeyPair();
            CryptoKeyPair user2 = cryptoSuite.generateRandomKeyPair();
            CryptoKeyPair withdrawAccount = cryptoSuite.generateRandomKeyPair();

            System.out.println("Admin Account: " + admin.getAddress());
            System.out.println("User1 Account: " + user1.getAddress());
            System.out.println("User2 Account: " + user2.getAddress());
            System.out.println("Withdraw Account: " + withdrawAccount.getAddress());
            System.out.println("---------------------------------------");

            // 设置管理员为当前使用的账户
            client.getCryptoSuite().setCryptoKeyPair(admin);

            // 1. 部署 ResourceCoinManager
            System.out.println("Deploying ResourceCoinManager...");
            ResourceCoinManager resourceCoinManager =
                    ResourceCoinManager.deploy(client, admin, withdrawAccount.getAddress());
            System.out.println("ResourceCoinManager deployed successfully.");
            System.out.println(
                    "ResourceCoinManager Address: " + resourceCoinManager.getContractAddress());
            System.out.println("---------------------------------------");

            // 2. 测试 registerAccount - 注册用户账户
            System.out.println("Testing registerAccount function...");
            String user1ID = "USER_001";
            String user2ID = "USER_002";

            System.out.println("Registering user1: " + user1ID + " -> " + user1.getAddress());
            TransactionReceipt registerReceipt1 =
                    resourceCoinManager.registerAccount(user1ID, user1.getAddress());
            System.out.println("Tx status: " + registerReceipt1.isStatusOK());
            System.out.println("TX hash: " + registerReceipt1.getTransactionHash());

            if (registerReceipt1.isStatusOK()) {
                // 验证注册结果
                String queriedAddress1 = resourceCoinManager.getAddressByUserID(user1ID);
                System.out.println("Queried address for " + user1ID + ": " + queriedAddress1);
                if (user1.getAddress().equalsIgnoreCase(queriedAddress1)) {
                    System.out.println("registerAccount verification: PASSED");
                } else {
                    System.out.println("registerAccount verification: FAILED");
                }
            }
            System.out.println("---------------------------------------");

            System.out.println("Registering user2: " + user2ID + " -> " + user2.getAddress());
            TransactionReceipt registerReceipt2 =
                    resourceCoinManager.registerAccount(user2ID, user2.getAddress());
            System.out.println("Tx status: " + registerReceipt2.isStatusOK());
            System.out.println("TX hash: " + registerReceipt2.getTransactionHash());
            System.out.println("---------------------------------------");

            // 3. 测试 updateAccount - 更新用户地址
            System.out.println("Testing updateAccount function...");
            CryptoKeyPair user1New = cryptoSuite.generateRandomKeyPair();
            System.out.println(
                    "Updating user1: " + user1ID + " -> " + user1New.getAddress() + " (new address)");
            TransactionReceipt updateReceipt =
                    resourceCoinManager.updateAccount(user1ID, user1New.getAddress());
            System.out.println("Tx status: " + updateReceipt.isStatusOK());
            System.out.println("TX hash: " + updateReceipt.getTransactionHash());

            if (updateReceipt.isStatusOK()) {
                // 验证更新结果
                String queriedAddress = resourceCoinManager.getAddressByUserID(user1ID);
                System.out.println("Queried address for " + user1ID + " after update: " + queriedAddress);
                if (user1New.getAddress().equalsIgnoreCase(queriedAddress)) {
                    System.out.println("updateAccount verification: PASSED");
                } else {
                    System.out.println("updateAccount verification: FAILED");
                }
            }
            System.out.println("---------------------------------------");

            // 4. 测试 issueEvidence - 铸币
            System.out.println("Testing issueEvidence function...");
            String issueOrderID = "ISSUE_ORDER_" + System.currentTimeMillis();
            BigInteger issueAmount = BigInteger.valueOf(10000);

            // 给 user1 铸币（使用更新后的地址）
            System.out.println(
                    "Issuing " + issueAmount + " coins to user1: " + user1New.getAddress());
            ResourceCoinManager.IssueItem issueItem =
                    new ResourceCoinManager.IssueItem(issueOrderID, user1New.getAddress(), issueAmount);
            TransactionReceipt issueReceipt = resourceCoinManager.issueEvidence(issueItem);
            System.out.println("Tx status: " + issueReceipt.isStatusOK());
            System.out.println("TX hash: " + issueReceipt.getTransactionHash());

            if (issueReceipt.isStatusOK()) {
                // 验证余额
                BigInteger balance1 = resourceCoinManager.balanceOf(user1New.getAddress());
                System.out.println("User1 balance after issue: " + balance1);
                if (balance1.equals(issueAmount)) {
                    System.out.println("issueEvidence verification: PASSED");
                } else {
                    System.out.println(
                            "issueEvidence verification: FAILED (expected: "
                                    + issueAmount
                                    + ", got: "
                                    + balance1
                                    + ")");
                }
            }
            System.out.println("---------------------------------------");

            // 给 user2 铸币
            String issueOrderID2 = "ISSUE_ORDER_2_" + System.currentTimeMillis();
            BigInteger issueAmount2 = BigInteger.valueOf(5000);
            System.out.println("Issuing " + issueAmount2 + " coins to user2: " + user2.getAddress());
            ResourceCoinManager.IssueItem issueItem2 =
                    new ResourceCoinManager.IssueItem(issueOrderID2, user2.getAddress(), issueAmount2);
            TransactionReceipt issueReceipt2 = resourceCoinManager.issueEvidence(issueItem2);
            System.out.println("Tx status: " + issueReceipt2.isStatusOK());
            System.out.println("TX hash: " + issueReceipt2.getTransactionHash());
            System.out.println("---------------------------------------");

            // 5. 测试 transferEvidence - 转账
            System.out.println("Testing transferEvidence function...");
            BigInteger transferAmount = BigInteger.valueOf(2000);
            String transferOrderID = "TRANSFER_ORDER_" + System.currentTimeMillis();

            System.out.println(
                    "Transferring "
                            + transferAmount
                            + " from user1 ("
                            + user1New.getAddress()
                            + ") to user2 ("
                            + user2.getAddress()
                            + ")");

            // 切换为 user1 来发起转账
            client.getCryptoSuite().setCryptoKeyPair(user1New);
            ResourceCoinManager resourceCoinManagerForUser1 =
                    ResourceCoinManager.load(
                            resourceCoinManager.getContractAddress(), client, user1New);

            ResourceCoinManager.TransferItem transferItem =
                    new ResourceCoinManager.TransferItem(
                            transferOrderID,
                            user1ID,
                            user2ID,
                            user1New.getAddress(),
                            user2.getAddress(),
                            transferAmount,
                            "Test transfer");

            TransactionReceipt transferReceipt =
                    resourceCoinManagerForUser1.transferEvidence(transferItem);
            System.out.println("Tx status: " + transferReceipt.isStatusOK());
            System.out.println("TX hash: " + transferReceipt.getTransactionHash());

            if (transferReceipt.isStatusOK()) {
                // 验证转账后的余额
                BigInteger balance1After = resourceCoinManager.balanceOf(user1New.getAddress());
                BigInteger balance2After = resourceCoinManager.balanceOf(user2.getAddress());
                System.out.println("User1 balance after transfer: " + balance1After);
                System.out.println("User2 balance after transfer: " + balance2After);

                BigInteger expectedBalance1 = issueAmount.subtract(transferAmount);
                BigInteger expectedBalance2 = issueAmount2.add(transferAmount);

                if (balance1After.equals(expectedBalance1) && balance2After.equals(expectedBalance2)) {
                    System.out.println("transferEvidence verification: PASSED");
                } else {
                    System.out.println(
                            "transferEvidence verification: FAILED");
                    System.out.println(
                            "Expected user1: "
                                    + expectedBalance1
                                    + ", got: "
                                    + balance1After);
                    System.out.println(
                            "Expected user2: "
                                    + expectedBalance2
                                    + ", got: "
                                    + balance2After);
                }
            }
            System.out.println("---------------------------------------");

            // 6. 测试 withdrawEvidence - 提现
            System.out.println("Testing withdrawEvidence function...");
            BigInteger withdrawAmount = BigInteger.valueOf(1000);
            String withdrawOrderID = "WITHDRAW_ORDER_" + System.currentTimeMillis();

            // 切换回管理员查看余额
            client.getCryptoSuite().setCryptoKeyPair(admin);
            BigInteger withdrawAccountBalanceBefore =
                    resourceCoinManager.balanceOf(withdrawAccount.getAddress());
            BigInteger user1BalanceBeforeWithdraw =
                    resourceCoinManager.balanceOf(user1New.getAddress());

            System.out.println(
                    "Withdrawing "
                            + withdrawAmount
                            + " from user1 ("
                            + user1New.getAddress()
                            + ") to withdrawAccount ("
                            + withdrawAccount.getAddress()
                            + ")");

            // 切换为 user1 来发起提现
            client.getCryptoSuite().setCryptoKeyPair(user1New);
            ResourceCoinManager resourceCoinManagerForWithdraw =
                    ResourceCoinManager.load(
                            resourceCoinManager.getContractAddress(), client, user1New);

            ResourceCoinManager.WithdrawItem withdrawItem =
                    new ResourceCoinManager.WithdrawItem(
                            withdrawOrderID,
                            user1ID,
                            user1New.getAddress(),
                            withdrawAmount,
                            "withdraw_account");

            TransactionReceipt withdrawReceipt =
                    resourceCoinManagerForWithdraw.withdrawEvidence(withdrawItem);
            System.out.println("Tx status: " + withdrawReceipt.isStatusOK());
            System.out.println("TX hash: " + withdrawReceipt.getTransactionHash());

            if (withdrawReceipt.isStatusOK()) {
                // 验证提现后的余额
                client.getCryptoSuite().setCryptoKeyPair(admin);
                BigInteger user1BalanceAfterWithdraw =
                        resourceCoinManager.balanceOf(user1New.getAddress());
                BigInteger withdrawAccountBalanceAfter =
                        resourceCoinManager.balanceOf(withdrawAccount.getAddress());

                System.out.println("User1 balance after withdraw: " + user1BalanceAfterWithdraw);
                System.out.println(
                        "WithdrawAccount balance after withdraw: " + withdrawAccountBalanceAfter);

                BigInteger expectedUser1Balance = user1BalanceBeforeWithdraw.subtract(withdrawAmount);
                BigInteger expectedWithdrawBalance =
                        withdrawAccountBalanceBefore.add(withdrawAmount);

                if (user1BalanceAfterWithdraw.equals(expectedUser1Balance)
                        && withdrawAccountBalanceAfter.equals(expectedWithdrawBalance)) {
                    System.out.println("withdrawEvidence verification: PASSED");
                } else {
                    System.out.println("withdrawEvidence verification: FAILED");
                    System.out.println(
                            "Expected user1: "
                                    + expectedUser1Balance
                                    + ", got: "
                                    + user1BalanceAfterWithdraw);
                    System.out.println(
                            "Expected withdrawAccount: "
                                    + expectedWithdrawBalance
                                    + ", got: "
                                    + withdrawAccountBalanceAfter);
                }
            }
            System.out.println("---------------------------------------");

            // 最终余额汇总
            System.out.println("Final balance summary:");
            System.out.println("User1 (" + user1New.getAddress() + "): " + resourceCoinManager.balanceOf(user1New.getAddress()));
            System.out.println("User2 (" + user2.getAddress() + "): " + resourceCoinManager.balanceOf(user2.getAddress()));
            System.out.println("WithdrawAccount (" + withdrawAccount.getAddress() + "): " + resourceCoinManager.balanceOf(withdrawAccount.getAddress()));

            blockNumber = client.getBlockNumber();
            System.out.println("Current BlockNumber : " + blockNumber.getBlockNumber());

            System.exit(0);
        } catch (Exception e) {
            e.printStackTrace();
            System.exit(0);
        }
    }
}


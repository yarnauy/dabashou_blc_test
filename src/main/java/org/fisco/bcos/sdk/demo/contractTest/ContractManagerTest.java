package org.fisco.bcos.sdk.demo.contractTest;

import java.io.IOException;
import java.math.BigInteger;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.example.dabashou_spring_demo.contracts.ContractManager;
import org.fisco.bcos.sdk.v3.codec.datatypes.DynamicArray;
import org.fisco.bcos.sdk.v3.codec.datatypes.generated.tuples.generated.Tuple6;
import org.fisco.bcos.sdk.v3.BcosSDK;
import org.fisco.bcos.sdk.v3.client.Client;
import org.fisco.bcos.sdk.v3.client.protocol.response.BlockNumber;
import org.fisco.bcos.sdk.v3.crypto.CryptoSuite;
import org.fisco.bcos.sdk.v3.crypto.keypair.CryptoKeyPair;
import org.fisco.bcos.sdk.v3.model.ConstantConfig;
import org.fisco.bcos.sdk.v3.model.TransactionReceipt;
import org.fisco.bcos.sdk.v3.transaction.model.exception.ContractException;

public class ContractManagerTest {
    private static Client client;

    public static void Usage() {
        System.out.println(" Usage:");
        System.out.println("===== ContractManager.sol test===========");
        System.out.println(
                " \t java -cp 'conf/:lib/*:apps/*' org.fisco.bcos.sdk.demo.contractTest.ContractManagerTest [groupId] [adminPemPath].");
    }

    public static void main(String[] args)
            throws ContractException, IOException, InterruptedException {
        try {
            String configFileName = ConstantConfig.CONFIG_FILE_NAME;
            URL configUrl =
                    ContractManagerTest.class.getClassLoader().getResource(configFileName);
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
            CryptoKeyPair signer1 = cryptoSuite.generateRandomKeyPair();
            CryptoKeyPair signer2 = cryptoSuite.generateRandomKeyPair();

            System.out.println("Admin Account: " + admin.getAddress());
            System.out.println("Signer1 Account: " + signer1.getAddress());
            System.out.println("Signer2 Account: " + signer2.getAddress());
            System.out.println("---------------------------------------");

            // 设置管理员为当前使用的账户
            client.getCryptoSuite().setCryptoKeyPair(admin);

            // 1. 部署 ContractManager
            System.out.println("Deploying ContractManager...");
            ContractManager contractManager = ContractManager.deploy(client, admin);
            System.out.println("ContractManager deployed successfully.");
            System.out.println(
                    "ContractManager Address: " + contractManager.getContractAddress());
            System.out.println("---------------------------------------");

            // 2. 测试 initContract - 初始化合同
            System.out.println("Testing initContract function...");
            long currentTimestamp = System.currentTimeMillis() / 1000;
            String contractID = "CONTRACT_" + System.currentTimeMillis();

            // 构造 docHash (32字节)
            byte[] docHash = "contract_document_hash_test_data_123456".getBytes(StandardCharsets.UTF_8);
            if (docHash.length > 32) {
                byte[] truncated = new byte[32];
                System.arraycopy(docHash, 0, truncated, 0, 32);
                docHash = truncated;
            } else if (docHash.length < 32) {
                byte[] padded = new byte[32];
                System.arraycopy(docHash, 0, padded, 0, docHash.length);
                docHash = padded;
            }

            ContractManager.ContractItem contractItem =
                    new ContractManager.ContractItem(
                            BigInteger.valueOf(currentTimestamp), contractID, docHash);

            System.out.println("Initializing contract:");
            System.out.println("  contractID: " + contractID);
            System.out.println("  timestamp: " + currentTimestamp);
            System.out.println("---------------------------------------");

            TransactionReceipt initReceipt = contractManager.initContract(contractItem);
            System.out.println("Tx status: " + initReceipt.isStatusOK());
            System.out.println("TX hash: " + initReceipt.getTransactionHash());

            if (initReceipt.isStatusOK()) {
                // 验证合同信息
                try {
                    Tuple6<BigInteger, String, byte[], String, DynamicArray<org.example.dabashou_spring_demo.contracts.ContractData.SignItem>, DynamicArray<org.example.dabashou_spring_demo.contracts.ContractData.AdvanceItem>> contractInfo = contractManager.getContractInfo(contractID);
                    if (contractInfo != null) {
                        BigInteger queriedTimestamp = contractInfo.getValue1();
                        String queriedID = contractInfo.getValue2();
                        byte[] queriedHash = contractInfo.getValue3();

                        System.out.println("Queried contract info:");
                        System.out.println("  contractID: " + queriedID);
                        System.out.println("  timestamp: " + queriedTimestamp);
                        System.out.println("  docHash matches: " + java.util.Arrays.equals(docHash, queriedHash));

                        if (contractID.equals(queriedID)
                                && queriedTimestamp.equals(BigInteger.valueOf(currentTimestamp))
                                && java.util.Arrays.equals(docHash, queriedHash)) {
                            System.out.println("initContract verification: PASSED");
                        } else {
                            System.out.println("initContract verification: FAILED");
                        }
                    }
                } catch (ContractException e) {
                    System.out.println("Query contract info failed: " + e.getMessage());
                }
            }
            System.out.println("---------------------------------------");

            // 3. 测试 advanceContract - 推进合同
            System.out.println("Testing advanceContract function...");
            long advanceTimestamp = System.currentTimeMillis() / 1000;

            // 构造 appendHash (32字节)
            byte[] appendHash = "advance_append_hash_test_data_123456".getBytes(StandardCharsets.UTF_8);
            if (appendHash.length > 32) {
                byte[] truncated = new byte[32];
                System.arraycopy(appendHash, 0, truncated, 0, 32);
                appendHash = truncated;
            } else if (appendHash.length < 32) {
                byte[] padded = new byte[32];
                System.arraycopy(appendHash, 0, padded, 0, appendHash.length);
                appendHash = padded;
            }

            ContractManager.AdvanceItem advanceItem =
                    new ContractManager.AdvanceItem(
                            BigInteger.valueOf(advanceTimestamp),
                            contractID,
                            appendHash,
                            "Contract advance comment");

            System.out.println("Advancing contract:");
            System.out.println("  contractID: " + contractID);
            System.out.println("  timestamp: " + advanceTimestamp);
            System.out.println("  comments: Contract advance comment");
            System.out.println("---------------------------------------");

            TransactionReceipt advanceReceipt = contractManager.advanceContract(advanceItem);
            System.out.println("Tx status: " + advanceReceipt.isStatusOK());
            System.out.println("TX hash: " + advanceReceipt.getTransactionHash());

            if (advanceReceipt.isStatusOK()) {
                // 验证推进信息
                try {
                    Tuple6<BigInteger, String, byte[], String, DynamicArray<org.example.dabashou_spring_demo.contracts.ContractData.SignItem>, DynamicArray<org.example.dabashou_spring_demo.contracts.ContractData.AdvanceItem>> contractInfo = contractManager.getContractInfo(contractID);
                    if (contractInfo != null) {
                        DynamicArray<org.example.dabashou_spring_demo.contracts.ContractData.AdvanceItem> advancesArray = contractInfo.getValue6();
                        List<org.example.dabashou_spring_demo.contracts.ContractData.AdvanceItem> advances = advancesArray.getValue();
                        if (advances != null && advances.size() > 0) {
                            org.example.dabashou_spring_demo.contracts.ContractData.AdvanceItem firstAdvance = advances.get(0);
                            System.out.println("Queried advance info:");
                            System.out.println("  contractID: " + firstAdvance.contractID);
                            System.out.println("  timestamp: " + firstAdvance.timestamp);
                            System.out.println("  comments: " + firstAdvance.comments);

                            if (contractID.equals(firstAdvance.contractID)
                                    && firstAdvance.timestamp.equals(BigInteger.valueOf(advanceTimestamp))) {
                                System.out.println("advanceContract verification: PASSED");
                            } else {
                                System.out.println("advanceContract verification: FAILED");
                            }
                        } else {
                            System.out.println("advanceContract verification: FAILED (no advances found)");
                        }
                    }
                } catch (ContractException e) {
                    System.out.println("Query advance info failed: " + e.getMessage());
                }
            }
            System.out.println("---------------------------------------");

            // 4. 测试 signContract - 签署合同
            System.out.println("Testing signContract function...");
            long signTimestamp1 = System.currentTimeMillis() / 1000;

            System.out.println("Signer1 signing contract:");
            System.out.println("  contractID: " + contractID);
            System.out.println("  signer: " + signer1.getAddress());
            System.out.println("  timestamp: " + signTimestamp1);
            System.out.println("---------------------------------------");

            // 切换为 signer1 来签署
            client.getCryptoSuite().setCryptoKeyPair(signer1);
            ContractManager contractManagerForSigner1 =
                    ContractManager.load(contractManager.getContractAddress(), client, signer1);

            TransactionReceipt signReceipt1 =
                    contractManagerForSigner1.signContract(
                            BigInteger.valueOf(signTimestamp1), contractID);
            System.out.println("Tx status: " + signReceipt1.isStatusOK());
            System.out.println("TX hash: " + signReceipt1.getTransactionHash());

            // signer2 也签署
            long signTimestamp2 = System.currentTimeMillis() / 1000;
            System.out.println("Signer2 signing contract:");
            System.out.println("  contractID: " + contractID);
            System.out.println("  signer: " + signer2.getAddress());
            System.out.println("  timestamp: " + signTimestamp2);
            System.out.println("---------------------------------------");

            client.getCryptoSuite().setCryptoKeyPair(signer2);
            ContractManager contractManagerForSigner2 =
                    ContractManager.load(contractManager.getContractAddress(), client, signer2);

            TransactionReceipt signReceipt2 =
                    contractManagerForSigner2.signContract(
                            BigInteger.valueOf(signTimestamp2), contractID);
            System.out.println("Tx status: " + signReceipt2.isStatusOK());
            System.out.println("TX hash: " + signReceipt2.getTransactionHash());

            if (signReceipt1.isStatusOK() && signReceipt2.isStatusOK()) {
                // 验证签署信息
                client.getCryptoSuite().setCryptoKeyPair(admin);
                try {
                    Tuple6<BigInteger, String, byte[], String, DynamicArray<org.example.dabashou_spring_demo.contracts.ContractData.SignItem>, DynamicArray<org.example.dabashou_spring_demo.contracts.ContractData.AdvanceItem>> contractInfo = contractManager.getContractInfo(contractID);
                    if (contractInfo != null) {
                        DynamicArray<org.example.dabashou_spring_demo.contracts.ContractData.SignItem> signsArray = contractInfo.getValue5();
                        List<org.example.dabashou_spring_demo.contracts.ContractData.SignItem> signs = signsArray.getValue();
                        if (signs != null && signs.size() >= 2) {
                            System.out.println("Queried sign info:");
                            System.out.println("  Total signs: " + signs.size());
                            for (org.example.dabashou_spring_demo.contracts.ContractData.SignItem sign : signs) {
                                System.out.println(
                                        "    Signer: "
                                                + sign.signer
                                                + ", timestamp: "
                                                + sign.timestamp);
                            }

                            boolean foundSigner1 = false;
                            boolean foundSigner2 = false;
                            for (org.example.dabashou_spring_demo.contracts.ContractData.SignItem sign : signs) {
                                if (sign.signer.equalsIgnoreCase(signer1.getAddress())) {
                                    foundSigner1 = true;
                                }
                                if (sign.signer.equalsIgnoreCase(signer2.getAddress())) {
                                    foundSigner2 = true;
                                }
                            }

                            if (foundSigner1 && foundSigner2) {
                                System.out.println("signContract verification: PASSED");
                            } else {
                                System.out.println("signContract verification: FAILED");
                            }
                        } else {
                            System.out.println("signContract verification: FAILED (signs not found)");
                        }
                    }
                } catch (ContractException e) {
                    System.out.println("Query sign info failed: " + e.getMessage());
                }
            }
            System.out.println("---------------------------------------");

            // 最终合同信息汇总
            System.out.println("Final contract summary:");
            try {
                Tuple6<BigInteger, String, byte[], String, DynamicArray<org.example.dabashou_spring_demo.contracts.ContractData.SignItem>, DynamicArray<org.example.dabashou_spring_demo.contracts.ContractData.AdvanceItem>> contractInfo = contractManager.getContractInfo(contractID);
                if (contractInfo != null) {
                    System.out.println("ContractID: " + contractID);
                    System.out.println("Timestamp: " + contractInfo.getValue1());
                    DynamicArray<org.example.dabashou_spring_demo.contracts.ContractData.SignItem> signsArray = contractInfo.getValue5();
                    System.out.println("Signs count: " + (signsArray != null && signsArray.getValue() != null ? signsArray.getValue().size() : 0));
                    DynamicArray<org.example.dabashou_spring_demo.contracts.ContractData.AdvanceItem> advancesArray = contractInfo.getValue6();
                    System.out.println("Advances count: " + (advancesArray != null && advancesArray.getValue() != null ? advancesArray.getValue().size() : 0));
                }
            } catch (ContractException e) {
                System.out.println("Query final contract info failed: " + e.getMessage());
            }

            blockNumber = client.getBlockNumber();
            System.out.println("Current BlockNumber : " + blockNumber.getBlockNumber());

            System.exit(0);
        } catch (Exception e) {
            e.printStackTrace();
            System.exit(0);
        }
    }
}


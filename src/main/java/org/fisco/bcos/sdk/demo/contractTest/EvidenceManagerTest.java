package org.fisco.bcos.sdk.demo.contractTest;

import java.io.IOException;
import java.math.BigInteger;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.example.dabashou_spring_demo.contracts.EvidenceManager;
import org.example.dabashou_spring_demo.contracts.EvidenceData;
import org.fisco.bcos.sdk.v3.codec.datatypes.generated.tuples.generated.Tuple2;
import org.fisco.bcos.sdk.v3.codec.datatypes.generated.tuples.generated.Tuple7;
import org.fisco.bcos.sdk.v3.BcosSDK;
import org.fisco.bcos.sdk.v3.client.Client;
import org.fisco.bcos.sdk.v3.client.protocol.response.BlockNumber;
import org.fisco.bcos.sdk.v3.crypto.CryptoSuite;
import org.fisco.bcos.sdk.v3.crypto.keypair.CryptoKeyPair;
import org.fisco.bcos.sdk.v3.model.ConstantConfig;
import org.fisco.bcos.sdk.v3.model.TransactionReceipt;
import org.fisco.bcos.sdk.v3.transaction.model.exception.ContractException;

public class EvidenceManagerTest {
    private static Client client;

    public static void Usage() {
        System.out.println(" Usage:");
        System.out.println("===== EvidenceManager.sol test===========");
        System.out.println(
                " \t java -cp 'conf/:lib/*:apps/*' org.fisco.bcos.sdk.demo.contractTest.EvidenceManagerTest [groupId] [adminPemPath].");
    }

    public static void main(String[] args)
            throws ContractException, IOException, InterruptedException {
        try {
            String configFileName = ConstantConfig.CONFIG_FILE_NAME;
            URL configUrl =
                    EvidenceManagerTest.class.getClassLoader().getResource(configFileName);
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
            CryptoKeyPair creator = cryptoSuite.getCryptoKeyPair();

            // 生成测试用户账户（用于审批）
            CryptoKeyPair approver1 = cryptoSuite.generateRandomKeyPair();
            CryptoKeyPair approver2 = cryptoSuite.generateRandomKeyPair();

            System.out.println("Creator Account: " + creator.getAddress());
            System.out.println("Approver1 Account: " + approver1.getAddress());
            System.out.println("Approver2 Account: " + approver2.getAddress());
            System.out.println("---------------------------------------");

            // 1. 部署 EvidenceManager
            System.out.println("Deploying EvidenceManager...");
            EvidenceManager evidenceManager = EvidenceManager.deploy(client, creator);
            System.out.println("EvidenceManager deployed successfully.");
            System.out.println(
                    "EvidenceManager Address: " + evidenceManager.getContractAddress());
            System.out.println("---------------------------------------");

            // 2. 测试 createEvidence - 创建证据（单签模式）
            System.out.println("Testing createEvidence function (single sign mode)...");
            long currentTimestamp = System.currentTimeMillis() / 1000;
            String evidenceID1 = "EVIDENCE_" + System.currentTimeMillis();
            BigInteger mode1 = BigInteger.valueOf(0); // 单签模式

            // 构造 contentHash (32字节)
            byte[] contentHash1 = "evidence_content_hash_test_data_123456".getBytes(StandardCharsets.UTF_8);
            if (contentHash1.length > 32) {
                byte[] truncated = new byte[32];
                System.arraycopy(contentHash1, 0, truncated, 0, 32);
                contentHash1 = truncated;
            } else if (contentHash1.length < 32) {
                byte[] padded = new byte[32];
                System.arraycopy(contentHash1, 0, padded, 0, contentHash1.length);
                contentHash1 = padded;
            }

            byte[] reserved1 = "reserved_data".getBytes(StandardCharsets.UTF_8);
            List<String> reserved2 = new ArrayList<>();
            reserved2.add("reserved_string_1");
            reserved2.add("reserved_string_2");

            System.out.println("Creating evidence (single sign mode):");
            System.out.println("  evidenceID: " + evidenceID1);
            System.out.println("  mode: " + mode1 + " (single sign)");
            System.out.println("  creator: " + creator.getAddress());
            System.out.println("---------------------------------------");

            client.getCryptoSuite().setCryptoKeyPair(creator);
            TransactionReceipt createReceipt1 =
                    evidenceManager.createEvidence(
                            BigInteger.valueOf(currentTimestamp),
                            evidenceID1,
                            contentHash1,
                            mode1,
                            reserved1,
                            reserved2);
            System.out.println("Tx status: " + createReceipt1.isStatusOK());
            System.out.println("TX hash: " + createReceipt1.getTransactionHash());

            if (createReceipt1.isStatusOK()) {
                // 验证证据信息
                try {
                    Tuple7<BigInteger, String, byte[], BigInteger, byte[], List<String>, String> evidenceInfo = evidenceManager.getEvidence(evidenceID1);
                    if (evidenceInfo != null) {
                        String queriedID = evidenceInfo.getValue2();
                        byte[] queriedHash = evidenceInfo.getValue3();
                        BigInteger queriedMode = evidenceInfo.getValue4();
                        String queriedCreator = evidenceInfo.getValue7();

                        System.out.println("Queried evidence info:");
                        System.out.println("  evidenceID: " + queriedID);
                        System.out.println("  mode: " + queriedMode);
                        System.out.println("  creator: " + queriedCreator);
                        System.out.println("  hash matches: " + java.util.Arrays.equals(contentHash1, queriedHash));

                        if (evidenceID1.equals(queriedID)
                                && queriedMode.equals(mode1)
                                && creator.getAddress().equalsIgnoreCase(queriedCreator)
                                && java.util.Arrays.equals(contentHash1, queriedHash)) {
                            System.out.println("createEvidence (single sign) verification: PASSED");
                        } else {
                            System.out.println("createEvidence (single sign) verification: FAILED");
                        }
                    }
                } catch (ContractException e) {
                    System.out.println("Query evidence info failed: " + e.getMessage());
                }
            }
            System.out.println("---------------------------------------");

            // 3. 测试 createEvidence - 创建证据（多签模式）
            System.out.println("Testing createEvidence function (multisig mode)...");
            String evidenceID2 = "EVIDENCE_MULTISIG_" + System.currentTimeMillis();
            BigInteger mode2 = BigInteger.valueOf(1); // 多签模式

            byte[] contentHash2 = "multisig_evidence_hash_test_data_123456".getBytes(StandardCharsets.UTF_8);
            if (contentHash2.length > 32) {
                byte[] truncated = new byte[32];
                System.arraycopy(contentHash2, 0, truncated, 0, 32);
                contentHash2 = truncated;
            } else if (contentHash2.length < 32) {
                byte[] padded = new byte[32];
                System.arraycopy(contentHash2, 0, padded, 0, contentHash2.length);
                contentHash2 = padded;
            }

            System.out.println("Creating evidence (multisig mode):");
            System.out.println("  evidenceID: " + evidenceID2);
            System.out.println("  mode: " + mode2 + " (multisig)");
            System.out.println("  creator: " + creator.getAddress());
            System.out.println("---------------------------------------");

            TransactionReceipt createReceipt2 =
                    evidenceManager.createEvidence(
                            BigInteger.valueOf(currentTimestamp),
                            evidenceID2,
                            contentHash2,
                            mode2,
                            reserved1,
                            reserved2);
            System.out.println("Tx status: " + createReceipt2.isStatusOK());
            System.out.println("TX hash: " + createReceipt2.getTransactionHash());
            System.out.println("---------------------------------------");

            // 4. 测试 approveEvidence - 审批证据（多签模式）
            System.out.println("Testing approveEvidence function...");
            long approveTimestamp1 = System.currentTimeMillis() / 1000;

            System.out.println("Approver1 approving evidence:");
            System.out.println("  evidenceID: " + evidenceID2);
            System.out.println("  approver: " + approver1.getAddress());
            System.out.println("  timestamp: " + approveTimestamp1);
            System.out.println("---------------------------------------");

            // 切换为 approver1 来审批
            client.getCryptoSuite().setCryptoKeyPair(approver1);
            EvidenceManager evidenceManagerForApprover1 =
                    EvidenceManager.load(evidenceManager.getContractAddress(), client, approver1);

            TransactionReceipt approveReceipt1 =
                    evidenceManagerForApprover1.approveEvidence(
                            BigInteger.valueOf(approveTimestamp1), evidenceID2);
            System.out.println("Tx status: " + approveReceipt1.isStatusOK());
            System.out.println("TX hash: " + approveReceipt1.getTransactionHash());

            // approver2 也审批
            long approveTimestamp2 = System.currentTimeMillis() / 1000;
            System.out.println("Approver2 approving evidence:");
            System.out.println("  evidenceID: " + evidenceID2);
            System.out.println("  approver: " + approver2.getAddress());
            System.out.println("  timestamp: " + approveTimestamp2);
            System.out.println("---------------------------------------");

            client.getCryptoSuite().setCryptoKeyPair(approver2);
            EvidenceManager evidenceManagerForApprover2 =
                    EvidenceManager.load(evidenceManager.getContractAddress(), client, approver2);

            TransactionReceipt approveReceipt2 =
                    evidenceManagerForApprover2.approveEvidence(
                            BigInteger.valueOf(approveTimestamp2), evidenceID2);
            System.out.println("Tx status: " + approveReceipt2.isStatusOK());
            System.out.println("TX hash: " + approveReceipt2.getTransactionHash());

            if (approveReceipt1.isStatusOK() && approveReceipt2.isStatusOK()) {
                // 验证审批信息
                try {
                    List<EvidenceData.Approval> approvals = evidenceManager.getApprovals(evidenceID2);
                    if (approvals != null && approvals.size() >= 2) {
                        System.out.println("Queried approval info:");
                        System.out.println("  Total approvals: " + approvals.size());
                        for (EvidenceData.Approval approval : approvals) {
                            System.out.println("    Approver: " + approval.approver);
                        }

                        boolean foundApprover1 = false;
                        boolean foundApprover2 = false;
                        for (EvidenceData.Approval approval : approvals) {
                            if (approval.approver.equalsIgnoreCase(approver1.getAddress())) {
                                foundApprover1 = true;
                            }
                            if (approval.approver.equalsIgnoreCase(approver2.getAddress())) {
                                foundApprover2 = true;
                            }
                        }

                        if (foundApprover1 && foundApprover2) {
                            System.out.println("approveEvidence verification: PASSED");
                        } else {
                            System.out.println("approveEvidence verification: FAILED");
                        }
                    } else {
                        System.out.println("approveEvidence verification: FAILED (approvals not found)");
                    }
                } catch (ContractException e) {
                    System.out.println("Query approval info failed: " + e.getMessage());
                }
            }
            System.out.println("---------------------------------------");

            // 5. 测试 verifyEvidence - 验证证据
            System.out.println("Testing verifyEvidence function...");

            // 验证证据1（使用正确的hash）
            System.out.println("Verifying evidence1 with correct hash:");
            System.out.println("  evidenceID: " + evidenceID1);
            System.out.println("---------------------------------------");

            client.getCryptoSuite().setCryptoKeyPair(creator);
            try {
                Tuple2<Boolean, String> verifyResult1 = evidenceManager.verifyEvidence(evidenceID1, contentHash1);
                if (verifyResult1 != null) {
                    Boolean isValid = verifyResult1.getValue1();
                    String message = verifyResult1.getValue2();
                    System.out.println("  isValid: " + isValid);
                    System.out.println("  message: " + message);
                    if (isValid) {
                        System.out.println("verifyEvidence (correct hash) verification: PASSED");
                    } else {
                        System.out.println("verifyEvidence (correct hash) verification: FAILED");
                    }
                }
            } catch (ContractException e) {
                System.out.println("Verify evidence1 failed: " + e.getMessage());
            }

            // 验证证据1（使用错误的hash）
            System.out.println("Verifying evidence1 with wrong hash:");
            byte[] wrongHash = "wrong_hash_test_data_1234567890123456".getBytes(StandardCharsets.UTF_8);
            if (wrongHash.length > 32) {
                byte[] truncated = new byte[32];
                System.arraycopy(wrongHash, 0, truncated, 0, 32);
                wrongHash = truncated;
            } else if (wrongHash.length < 32) {
                byte[] padded = new byte[32];
                System.arraycopy(wrongHash, 0, padded, 0, wrongHash.length);
                wrongHash = padded;
            }

            try {
                Tuple2<Boolean, String> verifyResult2 = evidenceManager.verifyEvidence(evidenceID1, wrongHash);
                if (verifyResult2 != null) {
                    Boolean isValid = verifyResult2.getValue1();
                    String message = verifyResult2.getValue2();
                    System.out.println("  isValid: " + isValid);
                    System.out.println("  message: " + message);
                    if (!isValid && message.contains("hash not match")) {
                        System.out.println("verifyEvidence (wrong hash) verification: PASSED");
                    } else {
                        System.out.println("verifyEvidence (wrong hash) verification: FAILED");
                    }
                }
            } catch (ContractException e) {
                System.out.println("Verify evidence1 with wrong hash failed: " + e.getMessage());
            }

            // 验证不存在的证据
            System.out.println("Verifying non-existent evidence:");
            String nonExistentID = "NON_EXISTENT_" + System.currentTimeMillis();
            try {
                Tuple2<Boolean, String> verifyResult3 = evidenceManager.verifyEvidence(nonExistentID, contentHash1);
                if (verifyResult3 != null) {
                    Boolean isValid = verifyResult3.getValue1();
                    String message = verifyResult3.getValue2();
                    System.out.println("  isValid: " + isValid);
                    System.out.println("  message: " + message);
                    if (!isValid && message.contains("evidence not found")) {
                        System.out.println("verifyEvidence (non-existent) verification: PASSED");
                    } else {
                        System.out.println("verifyEvidence (non-existent) verification: FAILED");
                    }
                }
            } catch (ContractException e) {
                System.out.println("Verify non-existent evidence failed: " + e.getMessage());
            }
            System.out.println("---------------------------------------");

            // 最终证据汇总
            System.out.println("Final evidence summary:");
            try {
                Tuple7<BigInteger, String, byte[], BigInteger, byte[], List<String>, String> evidence1Info = evidenceManager.getEvidence(evidenceID1);
                if (evidence1Info != null) {
                    System.out.println("Evidence1 ID: " + evidence1Info.getValue2());
                }
                Tuple7<BigInteger, String, byte[], BigInteger, byte[], List<String>, String> evidence2Info = evidenceManager.getEvidence(evidenceID2);
                if (evidence2Info != null) {
                    System.out.println("Evidence2 ID: " + evidence2Info.getValue2());
                    List<EvidenceData.Approval> approvals = evidenceManager.getApprovals(evidenceID2);
                    System.out.println("Evidence2 approvals count: " + (approvals != null ? approvals.size() : 0));
                }
            } catch (ContractException e) {
                System.out.println("Query final evidence info failed: " + e.getMessage());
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


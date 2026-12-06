package tests;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import utils.DockerComposeUtils;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static utils.BalanceAssertions.assertBalanceEquals;
import static utils.ClusterUtils.DEGRADED_TOPOLOGY;
import static utils.ClusterUtils.FAILURE_NODE;
import static utils.ClusterUtils.FULL_TOPOLOGY;
import static utils.ClusterUtils.awaitClusterCondition;
import static utils.ClusterUtils.getNodeNames;
import static utils.ClusterUtils.waitForTopology;

class NodeFailureTest extends BaseTest {

    private static final Logger log = LoggerFactory.getLogger(NodeFailureTest.class);

    private static final int ACCOUNT_ID = 5001;
    private static final int NEW_ACCOUNT_ID = 5002;

    private static final BigDecimal INITIAL_BALANCE = new BigDecimal("1000.00");
    private static final BigDecimal NEW_BALANCE = new BigDecimal("500.00");

    @BeforeEach
    void prepareTestData() {
        waitForTopology(client, FULL_TOPOLOGY);

        accountRepository.deleteAccounts(ACCOUNT_ID, NEW_ACCOUNT_ID);
        assertEquals(1L, accountRepository.insertAccount(ACCOUNT_ID, INITIAL_BALANCE));
    }

    @AfterEach
    void cleanUp() {
        log.info("Restoring cluster after failure test");

        DockerComposeUtils.startNode(FAILURE_NODE);
        waitForTopology(client, FULL_TOPOLOGY);

        accountRepository.deleteAccounts(ACCOUNT_ID, NEW_ACCOUNT_ID);
    }

    @Test
    void dataShouldRemainAvailableAfterSingleNodeFailure() {
        assertBalanceEquals(INITIAL_BALANCE, accountRepository.getBalance(ACCOUNT_ID));

        log.info("Simulating single node failure: {}", FAILURE_NODE);

        DockerComposeUtils.stopNode(FAILURE_NODE);
        waitForTopology(client, DEGRADED_TOPOLOGY);

        awaitClusterCondition()
                .untilAsserted(() ->
                        assertBalanceEquals(INITIAL_BALANCE, accountRepository.getBalance(ACCOUNT_ID)));

        log.info("Read availability verified during node failure");

        assertEquals(1L, accountRepository.insertAccount(NEW_ACCOUNT_ID, NEW_BALANCE));

        assertBalanceEquals(NEW_BALANCE, accountRepository.getBalance(NEW_ACCOUNT_ID));
        assertBalanceEquals(INITIAL_BALANCE, accountRepository.getBalance(ACCOUNT_ID));
        assertEquals(DEGRADED_TOPOLOGY, getNodeNames(client));

        log.info("Write availability and data integrity verified during node failure");
    }
}
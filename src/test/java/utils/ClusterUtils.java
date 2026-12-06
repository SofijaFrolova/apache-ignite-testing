package utils;

import config.TestConfig;
import org.apache.ignite.client.IgniteClient;
import org.awaitility.core.ConditionFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;

public final class ClusterUtils {

    private static final Logger log = LoggerFactory.getLogger(ClusterUtils.class);

    public static final String FAILURE_NODE = TestConfig.getString("cluster.failure.node");
    public static final Set<String> FULL_TOPOLOGY = TestConfig.getSet("cluster.nodes");
    public static final Set<String> DEGRADED_TOPOLOGY = createDegradedTopology();

    private static final Duration TIMEOUT = Duration.ofSeconds(TestConfig.getLong("await.timeout.seconds"));
    private static final Duration POLL_INTERVAL = Duration.ofSeconds(
            TestConfig.getLong("await.poll.interval.seconds"));

    private ClusterUtils() {
    }

    private static Set<String> createDegradedTopology() {
        Set<String> nodes = new HashSet<>(FULL_TOPOLOGY);

        if (!nodes.remove(FAILURE_NODE)) {
            throw new IllegalStateException("Failure node is not part of the configured topology");
        }

        return Set.copyOf(nodes);
    }

    public static Set<String> getNodeNames(IgniteClient client) {
        return client.cluster().nodes().stream()
                .map(node -> node.name())
                .collect(Collectors.toSet());
    }

    public static ConditionFactory awaitClusterCondition() {
        return await()
                .atMost(TIMEOUT)
                .pollInterval(POLL_INTERVAL);
    }

    public static void waitForTopology(IgniteClient client, Set<String> expectedNodes) {
        log.info("Waiting for cluster topology: {}", expectedNodes);

        awaitClusterCondition()
                .untilAsserted(() -> {
                    Set<String> actualNodes = getNodeNames(client);

                    log.debug("Current cluster topology: {}", actualNodes);

                    assertEquals(expectedNodes, actualNodes, "Unexpected cluster topology");
                });

        log.info("Expected cluster topology reached: {}", expectedNodes);
    }
}
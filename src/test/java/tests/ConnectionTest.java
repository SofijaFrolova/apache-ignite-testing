package tests;

import client.IgniteClientFactory;
import org.apache.ignite.client.IgniteClient;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static utils.ClusterUtils.FULL_TOPOLOGY;
import static utils.ClusterUtils.getNodeNames;

public class ConnectionTest {

    @Test
    void shouldConnectToConfiguredCluster() {
        try (IgniteClient client = IgniteClientFactory.createClient()) {
            assertEquals(FULL_TOPOLOGY, getNodeNames(client), "Unexpected cluster topology");
        }
    }
}
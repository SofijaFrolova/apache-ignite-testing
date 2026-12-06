package client;

import config.TestConfig;
import org.apache.ignite.client.IgniteClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;

public final class IgniteClientFactory {

    private static final Logger log = LoggerFactory.getLogger(IgniteClientFactory.class);

    private IgniteClientFactory() {
    }

    public static IgniteClient createClient() {
        String[] addresses = TestConfig.getArray("ignite.client.addresses");

        log.info("Connecting to Ignite cluster: {}", Arrays.toString(addresses));

        IgniteClient client = IgniteClient.builder()
                .addresses(addresses)
                .build();

        log.info("Ignite client connected successfully");

        return client;
    }
}
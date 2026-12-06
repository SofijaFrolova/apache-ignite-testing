package tests;

import client.IgniteClientFactory;
import org.apache.ignite.client.IgniteClient;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import repository.AccountRepository;

public abstract class BaseTest {

    private static final Logger log = LoggerFactory.getLogger(BaseTest.class);

    protected static IgniteClient client;
    protected static AccountRepository accountRepository;

    @BeforeAll
    static void setUp() {
        log.info("Initializing test infrastructure");

        client = IgniteClientFactory.createClient();
        accountRepository = new AccountRepository(client);
    }

    @BeforeEach
    void logTestStart(TestInfo testInfo) {
        log.info("Starting test: {}", testInfo.getDisplayName());
    }

    @AfterEach
    void logTestEnd(TestInfo testInfo) {
        log.info("Finished test lifecycle: {}", testInfo.getDisplayName());
    }

    @AfterAll
    static void tearDown() {
        if (client != null) {
            log.info("Closing Ignite client");
            client.close();
        }
    }
}
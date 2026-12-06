package tests;

import config.TestConfig;
import org.apache.ignite.sql.SqlException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.apache.ignite.lang.ErrorGroups.Transactions.ACQUIRE_LOCK_ERR;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static utils.BalanceAssertions.assertBalanceEquals;

class AccountsConcurrencyTest extends BaseTest {

    private static final Logger log = LoggerFactory.getLogger(AccountsConcurrencyTest.class);

    private static final int ACCOUNT_A = 3001;
    private static final int ACCOUNT_B = 3002;
    private static final int ACCOUNT_C = 3003;

    private static final int MAX_ATTEMPTS = TestConfig.getInt("transaction.retry.max.attempts");
    private static final long RETRY_BACKOFF = TestConfig.getLong("transaction.retry.backoff.ms");

    private static final long READY_TIMEOUT = TestConfig.getLong("concurrency.ready.timeout.seconds");
    private static final long TASK_TIMEOUT = TestConfig.getLong("concurrency.task.timeout.seconds");
    private static final long SHUTDOWN_TIMEOUT = TestConfig.getLong("concurrency.shutdown.timeout.seconds");

    private static final BigDecimal INITIAL_BALANCE = new BigDecimal("1000.00");

    @BeforeEach
    void prepareTestData() {
        accountRepository.deleteAccounts(ACCOUNT_A, ACCOUNT_B, ACCOUNT_C);

        for (int id : new int[]{ACCOUNT_A, ACCOUNT_B, ACCOUNT_C}) {
            assertEquals(1L, accountRepository.insertAccount(id, INITIAL_BALANCE));
        }
    }

    @AfterEach
    void cleanUp() {
        accountRepository.deleteAccounts(ACCOUNT_A, ACCOUNT_B, ACCOUNT_C);
    }

    @Test
    void shouldHandleConcurrentMoneyTransfers() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch readyLatch = new CountDownLatch(2);
        CountDownLatch startLatch = new CountDownLatch(1);

        try {
            Future<?> firstTransfer = executor.submit(() -> {
                readyLatch.countDown();
                awaitStart(startLatch);
                transferMoney(ACCOUNT_A, ACCOUNT_B, new BigDecimal("200.00"));
            });

            Future<?> secondTransfer = executor.submit(() -> {
                readyLatch.countDown();
                awaitStart(startLatch);
                transferMoney(ACCOUNT_A, ACCOUNT_C, new BigDecimal("300.00"));
            });

            assertTrue(readyLatch.await(READY_TIMEOUT, TimeUnit.SECONDS), "Both threads should be ready");

            log.info("Both worker threads are ready. Starting concurrent transfers");

            startLatch.countDown();

            firstTransfer.get(TASK_TIMEOUT, TimeUnit.SECONDS);
            secondTransfer.get(TASK_TIMEOUT, TimeUnit.SECONDS);

            log.info("Both concurrent transfers completed successfully");
        } finally {
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(SHUTDOWN_TIMEOUT, TimeUnit.SECONDS),
                    "Worker threads should terminate");
        }

        assertBalanceEquals(new BigDecimal("500.00"), accountRepository.getBalance(ACCOUNT_A));
        assertBalanceEquals(new BigDecimal("1200.00"), accountRepository.getBalance(ACCOUNT_B));
        assertBalanceEquals(new BigDecimal("1300.00"), accountRepository.getBalance(ACCOUNT_C));

        BigDecimal total = accountRepository.getBalance(ACCOUNT_A)
                .add(accountRepository.getBalance(ACCOUNT_B))
                .add(accountRepository.getBalance(ACCOUNT_C));

        assertBalanceEquals(new BigDecimal("3000.00"), total);

        log.info("Balance invariants verified successfully");
    }

    private void transferMoney(int fromAccount, int toAccount, BigDecimal amount) {
        if (MAX_ATTEMPTS < 1) {
            throw new IllegalStateException("Maximum transaction attempts must be positive");
        }

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                log.debug("Transfer {} -> {}, attempt {}/{}", fromAccount, toAccount, attempt, MAX_ATTEMPTS);

                client.transactions().runInTransaction(tx -> {
                    assertEquals(1L, accountRepository.changeBalance(tx, fromAccount, amount.negate()));
                    assertEquals(1L, accountRepository.changeBalance(tx, toAccount, amount));
                });

                log.info("Transfer {} -> {} committed on attempt {}", fromAccount, toAccount, attempt);

                return;
            } catch (SqlException e) {
                if (e.code() != ACQUIRE_LOCK_ERR || attempt == MAX_ATTEMPTS) {
                    log.error("Transfer {} -> {} failed on attempt {}", fromAccount, toAccount, attempt, e);
                    throw e;
                }

                log.warn("Lock conflict for transfer {} -> {}. Retrying, attempt {}/{}",
                        fromAccount, toAccount, attempt + 1, MAX_ATTEMPTS);

                waitBeforeRetry(attempt);
            }
        }
    }

    private void awaitStart(CountDownLatch latch) {
        try {
            if (!latch.await(READY_TIMEOUT, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Timed out waiting for start signal");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    private void waitBeforeRetry(int attempt) {
        try {
            long delay = RETRY_BACKOFF * attempt;

            log.debug("Waiting {} ms before transaction retry", delay);

            Thread.sleep(delay);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Transaction retry interrupted", e);
        }
    }
}
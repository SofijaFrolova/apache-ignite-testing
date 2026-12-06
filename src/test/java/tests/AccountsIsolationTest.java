package tests;

import org.apache.ignite.tx.Transaction;
import org.apache.ignite.tx.TransactionOptions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static utils.BalanceAssertions.assertBalanceEquals;

class AccountsIsolationTest extends BaseTest {

    private static final int ACCOUNT_ID = 4001;

    private static final BigDecimal INITIAL_BALANCE = new BigDecimal("1000.00");
    private static final BigDecimal UPDATED_BALANCE = new BigDecimal("800.00");

    @BeforeEach
    void prepareTestData() {
        accountRepository.deleteAccounts(ACCOUNT_ID);
        assertEquals(1L, accountRepository.insertAccount(ACCOUNT_ID, INITIAL_BALANCE));
    }

    @AfterEach
    void cleanUp() {
        accountRepository.deleteAccounts(ACCOUNT_ID);
    }

    @Test
    void shouldPreventDirtyReads() {
        Transaction writerTx = client.transactions().begin();

        try {
            assertEquals(1L, accountRepository.updateBalance(writerTx, ACCOUNT_ID, UPDATED_BALANCE));

            assertBalanceEquals(UPDATED_BALANCE, accountRepository.getBalance(writerTx, ACCOUNT_ID));
            assertBalanceEquals(INITIAL_BALANCE, readCommittedBalance());
        } catch (RuntimeException | AssertionError e) {
            writerTx.rollback();
            throw e;
        }

        writerTx.commit();

        assertBalanceEquals(UPDATED_BALANCE, readCommittedBalance());
    }

    private BigDecimal readCommittedBalance() {
        Transaction readerTx = client.transactions().begin(new TransactionOptions().readOnly(true));

        try {
            return accountRepository.getBalance(readerTx, ACCOUNT_ID);
        } finally {
            readerTx.rollback();
        }
    }
}
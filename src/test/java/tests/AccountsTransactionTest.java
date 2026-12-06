package tests;

import org.apache.ignite.sql.SqlException;
import org.apache.ignite.tx.Transaction;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.apache.ignite.lang.ErrorGroups.Sql.CONSTRAINT_VIOLATION_ERR;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static utils.BalanceAssertions.assertBalanceEquals;

class AccountsTransactionTest extends BaseTest {

    private static final int ACCOUNT_A = 2001;
    private static final int ACCOUNT_B = 2002;

    private static final BigDecimal INITIAL_BALANCE = new BigDecimal("1000.00");
    private static final BigDecimal TRANSFER_AMOUNT = new BigDecimal("200.00");

    @BeforeEach
    void prepareTestData() {
        accountRepository.deleteAccounts(ACCOUNT_A, ACCOUNT_B);

        assertEquals(1L, accountRepository.insertAccount(ACCOUNT_A, INITIAL_BALANCE));
        assertEquals(1L, accountRepository.insertAccount(ACCOUNT_B, INITIAL_BALANCE));
    }

    @AfterEach
    void cleanUp() {
        accountRepository.deleteAccounts(ACCOUNT_A, ACCOUNT_B);
    }

    @Test
    void shouldCommitMoneyTransfer() {
        client.transactions().runInTransaction(tx -> {
            transferMoney(tx);
        });

        assertBalanceEquals(new BigDecimal("800.00"), accountRepository.getBalance(ACCOUNT_A));
        assertBalanceEquals(new BigDecimal("1200.00"), accountRepository.getBalance(ACCOUNT_B));
        assertTotalBalance();
    }

    @Test
    void shouldRollbackMoneyTransfer() {
        Transaction tx = client.transactions().begin();

        try {
            transferMoney(tx);
        } finally {
            tx.rollback();
        }

        assertOriginalBalances();
    }

    @Test
    void shouldRollbackTransactionAfterPartialFailure() {
        Transaction tx = client.transactions().begin();

        try {
            assertEquals(1L, accountRepository.changeBalance(tx, ACCOUNT_A, TRANSFER_AMOUNT.negate()));

            SqlException exception = assertThrows(SqlException.class,
                    () -> accountRepository.insertAccount(tx, ACCOUNT_B, INITIAL_BALANCE));

            assertEquals(CONSTRAINT_VIOLATION_ERR, exception.code());
        } finally {
            tx.rollback();
        }

        assertOriginalBalances();
    }

    private void transferMoney(Transaction tx) {
        assertEquals(1L, accountRepository.changeBalance(tx, ACCOUNT_A, TRANSFER_AMOUNT.negate()));
        assertEquals(1L, accountRepository.changeBalance(tx, ACCOUNT_B, TRANSFER_AMOUNT));
    }

    private void assertOriginalBalances() {
        assertBalanceEquals(INITIAL_BALANCE, accountRepository.getBalance(ACCOUNT_A));
        assertBalanceEquals(INITIAL_BALANCE, accountRepository.getBalance(ACCOUNT_B));
        assertTotalBalance();
    }

    private void assertTotalBalance() {
        BigDecimal total = accountRepository.getBalance(ACCOUNT_A)
                .add(accountRepository.getBalance(ACCOUNT_B));

        assertBalanceEquals(new BigDecimal("2000.00"), total);
    }
}
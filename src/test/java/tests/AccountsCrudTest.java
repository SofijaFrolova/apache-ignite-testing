package tests;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static utils.BalanceAssertions.assertBalanceEquals;

class AccountsCrudTest extends BaseTest {

    private static final int ACCOUNT_ID = 1001;
    private static final BigDecimal INITIAL_BALANCE = new BigDecimal("1000.00");

    @BeforeEach
    void prepareTestData() {
        accountRepository.deleteAccounts(ACCOUNT_ID);
    }

    @AfterEach
    void cleanUp() {
        accountRepository.deleteAccounts(ACCOUNT_ID);
    }

    @Test
    void shouldCreateAccount() {
        insertTestAccount();

        assertTrue(accountRepository.accountExists(ACCOUNT_ID));
        assertBalanceEquals(INITIAL_BALANCE, accountRepository.getBalance(ACCOUNT_ID));
    }

    @Test
    void shouldReadAccount() {
        insertTestAccount();

        var account = accountRepository.getAccount(null, ACCOUNT_ID);

        assertEquals(ACCOUNT_ID, account.id());
        assertBalanceEquals(INITIAL_BALANCE, account.balance());
    }

    @Test
    void shouldUpdateAccount() {
        insertTestAccount();
        BigDecimal newBalance = new BigDecimal("1500.00");

        assertEquals(1L, accountRepository.updateBalance(ACCOUNT_ID, newBalance));

        assertBalanceEquals(newBalance, accountRepository.getBalance(ACCOUNT_ID));
    }

    @Test
    void shouldDeleteAccount() {
        insertTestAccount();

        assertEquals(1L, accountRepository.deleteAccounts(ACCOUNT_ID));

        assertFalse(accountRepository.accountExists(ACCOUNT_ID));
    }

    private void insertTestAccount() {
        assertEquals(1L, accountRepository.insertAccount(ACCOUNT_ID, INITIAL_BALANCE));
    }
}
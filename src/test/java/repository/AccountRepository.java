package repository;

import org.apache.ignite.client.IgniteClient;
import org.apache.ignite.tx.Transaction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

public class AccountRepository {

    private static final Logger log = LoggerFactory.getLogger(AccountRepository.class);

    private final IgniteClient client;

    public AccountRepository(IgniteClient client) {
        this.client = client;
    }

    public record Account(int id, BigDecimal balance) {
    }

    public long insertAccount(int accountId, BigDecimal balance) {
        return insertAccount(null, accountId, balance);
    }

    public long insertAccount(Transaction tx, int accountId, BigDecimal balance) {
        return executeUpdate(tx, "INSERT INTO accounts (id, balance) VALUES (?, ?)", accountId, balance);
    }

    public BigDecimal getBalance(int accountId) {
        return getBalance(null, accountId);
    }

    public BigDecimal getBalance(Transaction tx, int accountId) {
        return getAccount(tx, accountId).balance();
    }

    public Account getAccount(Transaction tx, int accountId) {
        log.debug("Reading account: {}", accountId);

        try (var result = client.sql().execute(tx,
                "SELECT id, balance FROM accounts WHERE id = ?", accountId)) {

            if (!result.hasNext()) {
                throw new NoSuchElementException("Account not found: " + accountId);
            }

            var row = result.next();
            Account account = new Account(row.intValue("ID"), row.decimalValue("BALANCE"));

            if (result.hasNext()) {
                throw new IllegalStateException("Multiple rows for account: " + accountId);
            }

            return account;
        }
    }

    public long updateBalance(int accountId, BigDecimal balance) {
        return updateBalance(null, accountId, balance);
    }

    public long updateBalance(Transaction tx, int accountId, BigDecimal balance) {
        return executeUpdate(tx, "UPDATE accounts SET balance = ? WHERE id = ?", balance, accountId);
    }

    public long changeBalance(Transaction tx, int accountId, BigDecimal amount) {
        return executeUpdate(tx, "UPDATE accounts SET balance = balance + ? WHERE id = ?", amount, accountId);
    }

    public boolean accountExists(int accountId) {
        log.debug("Checking whether account exists: {}", accountId);

        try (var result = client.sql().execute(null, "SELECT id FROM accounts WHERE id = ?", accountId)) {
            return result.hasNext();
        }
    }

    public long deleteAccounts(int... accountIds) {
        if (accountIds.length == 0) {
            return 0L;
        }

        String placeholders = Arrays.stream(accountIds)
                .mapToObj(id -> "?")
                .collect(Collectors.joining(", "));

        Object[] parameters = Arrays.stream(accountIds).boxed().toArray();

        return executeUpdate(null, "DELETE FROM accounts WHERE id IN (" + placeholders + ")", parameters);
    }

    private long executeUpdate(Transaction tx, String sql, Object... parameters) {
        log.debug("Executing SQL: {}", sql);

        try (var result = client.sql().execute(tx, sql, parameters)) {
            long affectedRows = result.affectedRows();

            log.debug("Affected rows: {}", affectedRows);

            return affectedRows;
        }
    }
}
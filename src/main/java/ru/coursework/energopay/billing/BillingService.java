package ru.coursework.energopay.billing;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.coursework.energopay.billing.dto.response.AccountResponse;
import ru.coursework.energopay.billing.dto.response.BillResponse;
import ru.coursework.energopay.billing.dto.response.ClientResponse;
import ru.coursework.energopay.billing.dto.response.PaymentResponse;
import ru.coursework.energopay.billing.dto.response.ReadingResponse;
import ru.coursework.energopay.billing.model.BillStatus;
import ru.coursework.energopay.billing.model.PaymentStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class BillingService {
    private final JdbcTemplate jdbc;

    public BillingService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public long userId(String email) {
        return jdbc.queryForObject("SELECT id FROM users WHERE email = ?", Long.class, email);
    }

    public AccountResponse account(long userId) {
        BigDecimal balance = jdbc.queryForObject(
                "SELECT COALESCE(SUM(amount), 0) FROM bills WHERE user_id = ? AND status = ?",
                BigDecimal.class,
                userId,
                BillStatus.UNPAID.name()
        );
        return new AccountResponse(userId, lastReading(userId), tariff(), balance);
    }

    public BigDecimal tariff() {
        return jdbc.queryForObject("SELECT tariff FROM billing_settings WHERE id = 1", BigDecimal.class);
    }

    public List<ReadingResponse> readings(long userId) {
        return jdbc.query("SELECT * FROM readings WHERE user_id = ? ORDER BY id DESC", (resultSet, row) ->
                new ReadingResponse(
                        resultSet.getLong("id"),
                        resultSet.getString("period"),
                        resultSet.getLong("previous_value"),
                        resultSet.getLong("current_value"),
                        resultSet.getLong("current_value") - resultSet.getLong("previous_value"),
                        resultSet.getTimestamp("created_at").toLocalDateTime()
                ), userId);
    }

    public List<BillResponse> bills(long userId, BillStatus status, LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) badRequest("Дата начала позже даты окончания");
        String statusValue = status == null ? "" : status.name();
        return jdbc.query("""
                SELECT * FROM bills WHERE user_id = ?
                AND (? = '' OR status = ?)
                AND created_at >= ? AND created_at < ? ORDER BY id DESC
                """, this::mapBill, userId, statusValue, statusValue,
                (from == null ? LocalDate.of(2000, 1, 1) : from).atStartOfDay(),
                (to == null ? LocalDate.of(9998, 12, 31) : to).plusDays(1).atStartOfDay());
    }

    public BillResponse bill(long userId, long id) {
        return jdbc.query("SELECT * FROM bills WHERE id = ? AND user_id = ?", this::mapBill, id, userId)
                .stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Счёт не найден"));
    }

    @Transactional
    public BillResponse submitReading(long userId, long value) {
        lockClient(userId);
        return createBill(userId, YearMonth.now().toString(), value, tariff(), true);
    }

    @Transactional
    public BillResponse manualBill(long userId, String period, long currentValue, BigDecimal tariff) {
        lockClient(userId);
        YearMonth parsed;
        try {
            parsed = YearMonth.parse(period);
        } catch (DateTimeParseException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Период должен иметь формат ГГГГ-ММ");
        }
        if (parsed.isAfter(YearMonth.now())) badRequest("Нельзя выставить счёт за будущий период");
        return createBill(userId, period, currentValue, tariff, false);
    }

    private BillResponse createBill(long userId, String period, long value, BigDecimal tariff, boolean withReading) {
        String latest = jdbc.queryForObject("SELECT MAX(period) FROM bills WHERE user_id = ?", String.class, userId);
        if (latest != null && period.compareTo(latest) <= 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "За этот или более поздний период уже выставлен счёт");
        }
        long previous = lastReading(userId);
        if (value <= previous || value > 999999999L) badRequest("Показания должны быть больше предыдущих и не превышать 999999999");
        BigDecimal amount = BigDecimal.valueOf(value - previous).multiply(tariff).setScale(2, RoundingMode.HALF_UP);
        Long readingId = null;
        if (withReading) {
            readingId = jdbc.queryForObject("""
                            INSERT INTO readings (user_id, period, previous_value, current_value)
                            VALUES (?, ?, ?, ?) RETURNING id
                            """,
                    Long.class, userId, period, previous, value);
        }
        long billId = jdbc.queryForObject("""
                        INSERT INTO bills (user_id, reading_id, period, previous_value, current_value, tariff, amount)
                        VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING id
                        """,
                Long.class, userId, readingId, period, previous, value, tariff, amount);
        return bill(userId, billId);
    }

    private void lockClient(long userId) {
        var clients = jdbc.queryForList(
                "SELECT id FROM users WHERE id = ? AND role = 'CLIENT' FOR UPDATE",
                Long.class,
                userId
        );
        if (clients.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Клиент не найден");
        }
    }

    public List<PaymentResponse> payments(long userId) {
        return jdbc.query("""
                SELECT p.* FROM payments p
                JOIN bills b ON b.id = p.bill_id
                WHERE b.user_id = ? ORDER BY p.id DESC
                """, this::mapPayment, userId);
    }

    @Transactional
    public PaymentResponse pay(long userId, long billId, boolean simulateFailure) {
        BillResponse bill = jdbc.query(
                        "SELECT * FROM bills WHERE id = ? AND user_id = ? FOR UPDATE",
                        this::mapBill,
                        billId,
                        userId
                )
                .stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Счёт не найден"));
        if (bill.status() == BillStatus.PAID) throw new ResponseStatusException(HttpStatus.CONFLICT, "Счёт уже оплачен");
        long paymentId = jdbc.queryForObject(
                "INSERT INTO payments (bill_id, amount, status) VALUES (?, ?, ?) RETURNING id",
                Long.class,
                billId,
                bill.amount(),
                PaymentStatus.PROCESSING.name()
        );

        PaymentStatus finalStatus = simulateFailure ? PaymentStatus.FAILED : PaymentStatus.SUCCESS;
        jdbc.update(
                "UPDATE payments SET status = ? WHERE id = ?",
                finalStatus.name(),
                paymentId
        );
        if (finalStatus == PaymentStatus.SUCCESS) jdbc.update(
                "UPDATE bills SET status = ? WHERE id = ?",
                BillStatus.PAID.name(),
                billId
        );
        return jdbc.queryForObject(
                "SELECT * FROM payments WHERE id = ?",
                this::mapPayment,
                paymentId
        );
    }

    public List<ClientResponse> clients() {
        return jdbc.query("SELECT id, fio, email FROM users WHERE role = 'CLIENT' ORDER BY id", (resultSet, row) ->
                new ClientResponse(
                        resultSet.getLong("id"),
                        resultSet.getString("fio"),
                        resultSet.getString("email")
                ));
    }

    @Transactional
    public void updateTariff(BigDecimal value) {
        jdbc.update("UPDATE billing_settings SET tariff = ? WHERE id = 1", value);
    }

    private long lastReading(long userId) {
        return jdbc.queryForObject(
                "SELECT COALESCE(MAX(current_value), 0) FROM bills WHERE user_id = ?",
                Long.class,
                userId
        );
    }

    private BillResponse mapBill(ResultSet resultSet, int row) throws SQLException {
        return new BillResponse(
                resultSet.getLong("id"),
                resultSet.getLong("user_id"),
                resultSet.getString("period"),
                resultSet.getLong("previous_value"),
                resultSet.getLong("current_value"),
                resultSet.getLong("current_value") - resultSet.getLong("previous_value"),
                resultSet.getBigDecimal("tariff"),
                resultSet.getBigDecimal("amount"),
                BillStatus.valueOf(resultSet.getString("status")),
                resultSet.getTimestamp("created_at").toLocalDateTime()
        );
    }

    private PaymentResponse mapPayment(ResultSet resultSet, int row) throws SQLException {
        return new PaymentResponse(
                resultSet.getLong("id"),
                resultSet.getLong("bill_id"),
                resultSet.getBigDecimal("amount"),
                PaymentStatus.valueOf(resultSet.getString("status")),
                resultSet.getTimestamp("created_at").toLocalDateTime()
        );
    }

    private void badRequest(String message) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}

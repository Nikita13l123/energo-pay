package ru.coursework.energopay.billing;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import ru.coursework.energopay.billing.dto.request.ManualBillRequest;
import ru.coursework.energopay.billing.dto.request.PaymentRequest;
import ru.coursework.energopay.billing.dto.request.ReadingRequest;
import ru.coursework.energopay.billing.dto.request.TariffRequest;
import ru.coursework.energopay.billing.dto.response.AccountResponse;
import ru.coursework.energopay.billing.dto.response.BillResponse;
import ru.coursework.energopay.billing.dto.response.ClientResponse;
import ru.coursework.energopay.billing.dto.response.PaymentResponse;
import ru.coursework.energopay.billing.dto.response.ReadingResponse;
import ru.coursework.energopay.billing.model.BillStatus;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
public class BillingController {
    private final BillingService billing;

    public BillingController(BillingService billing) {
        this.billing = billing;
    }

    @GetMapping("/account")
    public AccountResponse account(Authentication auth) {
        return billing.account(billing.userId(auth.getName()));
    }

    @GetMapping("/readings")
    public List<ReadingResponse> readings(Authentication auth) {
        return billing.readings(billing.userId(auth.getName()));
    }

    @PostMapping("/readings")
    @ResponseStatus(org.springframework.http.HttpStatus.CREATED)
    public BillResponse submitReading(Authentication auth, @Valid @RequestBody ReadingRequest body) {
        return billing.submitReading(billing.userId(auth.getName()), body.value());
    }

    @GetMapping("/bills")
    public List<BillResponse> bills(Authentication auth, @RequestParam(required = false) BillStatus status,
                                    @RequestParam(required = false) LocalDate from,
                                    @RequestParam(required = false) LocalDate to) {
        return billing.bills(billing.userId(auth.getName()), status, from, to);
    }

    @GetMapping("/bills/{id}")
    public BillResponse bill(Authentication auth, @PathVariable long id) {
        return billing.bill(billing.userId(auth.getName()), id);
    }

    @PostMapping("/bills/{id}/payments")
    @ResponseStatus(org.springframework.http.HttpStatus.CREATED)
    public PaymentResponse pay(Authentication auth, @PathVariable long id, @Valid @RequestBody PaymentRequest body) {
        return billing.pay(billing.userId(auth.getName()), id, body.simulateFailure());
    }

    @GetMapping("/payments")
    public List<PaymentResponse> payments(Authentication auth) {
        return billing.payments(billing.userId(auth.getName()));
    }

    @GetMapping("/staff/clients")
    public List<ClientResponse> clients() {
        return billing.clients();
    }

    @GetMapping("/staff/bills")
    public List<BillResponse> clientBills(@RequestParam long userId) {
        return billing.bills(userId, null, null, null);
    }

    @PostMapping("/staff/bills")
    @ResponseStatus(org.springframework.http.HttpStatus.CREATED)
    public BillResponse manualBill(@Valid @RequestBody ManualBillRequest body) {
        return billing.manualBill(body.userId(), body.period(), body.currentValue(), body.tariff());
    }

    @PutMapping("/staff/tariff")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void tariff(@Valid @RequestBody TariffRequest body) {
        billing.updateTariff(body.tariff());
    }
}

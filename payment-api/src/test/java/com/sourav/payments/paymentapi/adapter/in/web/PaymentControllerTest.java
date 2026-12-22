package com.sourav.payments.paymentapi.adapter.in.web;

import com.sourav.payments.paymentapi.application.CreatePaymentCommand;
import com.sourav.payments.paymentapi.application.PaymentNotFoundException;
import com.sourav.payments.paymentapi.application.PaymentService;
import com.sourav.payments.paymentapi.domain.InvalidPaymentException;
import com.sourav.payments.paymentapi.domain.Money;
import com.sourav.payments.paymentapi.domain.Payment;
import com.sourav.payments.paymentapi.domain.PaymentId;
import com.sourav.payments.paymentapi.domain.PaymentStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.math.BigDecimal;

import static com.sourav.payments.paymentapi.adapter.in.web.WebConstants.*;
import static com.sourav.payments.paymentapi.adapter.in.web.WebTestData.*;
import static com.sourav.payments.paymentapi.domain.DomainConstants.MSG_UNKNOWN_CURRENCY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

@WebMvcTest(PaymentController.class)
class PaymentControllerTest {

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    PaymentService paymentService;

    private final Payment payment = Payment.create(
            Money.of(new BigDecimal(AMOUNT), EUR), DEBTOR_ACCOUNT, CREDITOR_ACCOUNT, T0);

    @Test
    void createReturns201WithLocation() {
        given(paymentService.createPayment(any())).willReturn(payment);

        var response = post(VALID_BODY);

        assertThat(response).hasStatus(HttpStatus.CREATED)
                .hasHeader(HttpHeaders.LOCATION, BASE_URL + PAYMENTS_V1 + PATH_SEPARATOR + payment.id());
        assertThat(response).bodyJson().extractingPath(JSON_ID).isEqualTo(payment.id().toString());
        assertThat(response).bodyJson().extractingPath(JSON_STATUS).isEqualTo(PaymentStatus.PENDING.name());
        assertThat(response).bodyJson().extractingPath(JSON_CURRENCY).isEqualTo(EUR);
        then(paymentService).should().createPayment(new CreatePaymentCommand(
                new BigDecimal(AMOUNT), EUR, DEBTOR_ACCOUNT, CREDITOR_ACCOUNT));
    }

    @Test
    void invalidBodyIs400() {
        var response = post(INVALID_BODY);

        assertThat(response).hasStatus(HttpStatus.BAD_REQUEST)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        then(paymentService).should(never()).createPayment(any());
    }

    @Test
    void malformedJsonIs400() {
        assertThat(post(MALFORMED_JSON)).hasStatus(HttpStatus.BAD_REQUEST);
        then(paymentService).should(never()).createPayment(any());
    }

    @Test
    void domainValidationErrorIs400() {
        var message = MSG_UNKNOWN_CURRENCY.formatted(UNKNOWN_CURRENCY);
        given(paymentService.createPayment(any())).willThrow(new InvalidPaymentException(message));

        var response = post(VALID_BODY);

        assertThat(response).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(response).bodyJson().extractingPath(JSON_TITLE).isEqualTo(TITLE_INVALID_PAYMENT);
        assertThat(response).bodyJson().extractingPath(JSON_DETAIL).isEqualTo(message);
    }

    @Test
    void getReturnsPayment() {
        given(paymentService.getPayment(payment.id())).willReturn(payment);

        var response = mvc.get().uri(PAYMENT_BY_ID_V1, payment.id().value()).exchange();

        assertThat(response).hasStatusOk();
        assertThat(response).bodyJson().extractingPath(JSON_DEBTOR_ACCOUNT).isEqualTo(DEBTOR_ACCOUNT);
    }

    @Test
    void unknownPaymentIs404() {
        var id = PaymentId.newId();
        given(paymentService.getPayment(id)).willThrow(new PaymentNotFoundException(id));

        var response = mvc.get().uri(PAYMENT_BY_ID_V1, id.value()).exchange();

        assertThat(response).hasStatus(HttpStatus.NOT_FOUND)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(response).bodyJson().extractingPath(JSON_TITLE).isEqualTo(TITLE_PAYMENT_NOT_FOUND);
    }

    @Test
    void invalidIdIs400() {
        assertThat(mvc.get().uri(PAYMENT_BY_ID_V1, INVALID_ID)).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void unsupportedApiVersionIs400() {
        var response = mvc.post().uri(PAYMENTS_UNSUPPORTED_VERSION)
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_BODY)
                .exchange();

        assertThat(response).hasStatus(HttpStatus.BAD_REQUEST);
        then(paymentService).should(never()).createPayment(any());
    }

    private MvcTestResult post(String body) {
        return mvc.post().uri(PAYMENTS_V1)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
                .exchange();
    }
}

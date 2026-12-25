package com.sourav.payments.paymentapi.adapter.in.web;

import com.sourav.payments.paymentapi.application.CreatePaymentCommand;
import com.sourav.payments.paymentapi.application.CreatePaymentResult;
import com.sourav.payments.paymentapi.application.IdempotencyKeyReusedException;
import com.sourav.payments.paymentapi.application.PaymentNotFoundException;
import com.sourav.payments.paymentapi.application.PaymentService;
import com.sourav.payments.paymentapi.domain.IdempotencyKey;
import com.sourav.payments.paymentapi.domain.InvalidPaymentException;
import com.sourav.payments.paymentapi.domain.Money;
import com.sourav.payments.paymentapi.domain.Payment;
import com.sourav.payments.paymentapi.domain.PaymentId;
import com.sourav.payments.paymentapi.domain.PaymentStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.math.BigDecimal;

import static com.sourav.payments.paymentapi.adapter.in.web.WebConstants.HEADER_IDEMPOTENCY_KEY;
import static com.sourav.payments.paymentapi.adapter.in.web.WebConstants.MSG_HEADER_SENT_MORE_THAN_ONCE;
import static com.sourav.payments.paymentapi.adapter.in.web.WebConstants.TITLE_IDEMPOTENCY_KEY_REUSED;
import static com.sourav.payments.paymentapi.adapter.in.web.WebConstants.TITLE_INVALID_PAYMENT;
import static com.sourav.payments.paymentapi.adapter.in.web.WebConstants.TITLE_PAYMENT_NOT_FOUND;
import static com.sourav.payments.paymentapi.adapter.in.web.WebTestData.AMOUNT;
import static com.sourav.payments.paymentapi.adapter.in.web.WebTestData.BASE_URL;
import static com.sourav.payments.paymentapi.adapter.in.web.WebTestData.BLANK_KEY;
import static com.sourav.payments.paymentapi.adapter.in.web.WebTestData.CREDITOR_ACCOUNT;
import static com.sourav.payments.paymentapi.adapter.in.web.WebTestData.DEBTOR_ACCOUNT;
import static com.sourav.payments.paymentapi.adapter.in.web.WebTestData.EUR;
import static com.sourav.payments.paymentapi.adapter.in.web.WebTestData.IDEMPOTENCY_KEY;
import static com.sourav.payments.paymentapi.adapter.in.web.WebTestData.INVALID_BODY;
import static com.sourav.payments.paymentapi.adapter.in.web.WebTestData.INVALID_ID;
import static com.sourav.payments.paymentapi.adapter.in.web.WebTestData.JSON_CURRENCY;
import static com.sourav.payments.paymentapi.adapter.in.web.WebTestData.JSON_DEBTOR_ACCOUNT;
import static com.sourav.payments.paymentapi.adapter.in.web.WebTestData.JSON_DETAIL;
import static com.sourav.payments.paymentapi.adapter.in.web.WebTestData.JSON_ID;
import static com.sourav.payments.paymentapi.adapter.in.web.WebTestData.JSON_STATUS;
import static com.sourav.payments.paymentapi.adapter.in.web.WebTestData.JSON_TITLE;
import static com.sourav.payments.paymentapi.adapter.in.web.WebTestData.KEY_WITH_COMMA;
import static com.sourav.payments.paymentapi.adapter.in.web.WebTestData.KEY_WITH_SPACE;
import static com.sourav.payments.paymentapi.adapter.in.web.WebTestData.MALFORMED_JSON;
import static com.sourav.payments.paymentapi.adapter.in.web.WebTestData.PATH_SEPARATOR;
import static com.sourav.payments.paymentapi.adapter.in.web.WebTestData.PAYMENTS_UNSUPPORTED_VERSION;
import static com.sourav.payments.paymentapi.adapter.in.web.WebTestData.PAYMENTS_V1;
import static com.sourav.payments.paymentapi.adapter.in.web.WebTestData.PAYMENT_BY_ID_V1;
import static com.sourav.payments.paymentapi.adapter.in.web.WebTestData.T0;
import static com.sourav.payments.paymentapi.adapter.in.web.WebTestData.UNKNOWN_CURRENCY;
import static com.sourav.payments.paymentapi.adapter.in.web.WebTestData.VALID_BODY;
import static com.sourav.payments.paymentapi.application.ApplicationConstants.MSG_IDEMPOTENCY_KEY_REUSED;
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
            new IdempotencyKey(IDEMPOTENCY_KEY), Money.of(new BigDecimal(AMOUNT), EUR),
            DEBTOR_ACCOUNT, CREDITOR_ACCOUNT, T0);

    @Test
    void createReturns201WithLocation() {
        given(paymentService.createPayment(any())).willReturn(new CreatePaymentResult(payment, true));

        var response = post(VALID_BODY);

        assertThat(response).hasStatus(HttpStatus.CREATED)
                .hasHeader(HttpHeaders.LOCATION, BASE_URL + PAYMENTS_V1 + PATH_SEPARATOR + payment.id());
        assertThat(response).bodyJson().extractingPath(JSON_ID).isEqualTo(payment.id().toString());
        assertThat(response).bodyJson().extractingPath(JSON_STATUS).isEqualTo(PaymentStatus.PENDING.name());
        assertThat(response).bodyJson().extractingPath(JSON_CURRENCY).isEqualTo(EUR);
        then(paymentService).should().createPayment(new CreatePaymentCommand(
                new IdempotencyKey(IDEMPOTENCY_KEY), new BigDecimal(AMOUNT), EUR,
                DEBTOR_ACCOUNT, CREDITOR_ACCOUNT));
    }

    @Test
    void repeatedRequestReturns200WithOriginalPayment() {
        given(paymentService.createPayment(any())).willReturn(new CreatePaymentResult(payment, false));

        var response = post(VALID_BODY);

        assertThat(response).hasStatusOk()
                .hasHeader(HttpHeaders.LOCATION, BASE_URL + PAYMENTS_V1 + PATH_SEPARATOR + payment.id());
        assertThat(response).bodyJson().extractingPath(JSON_ID).isEqualTo(payment.id().toString());
    }

    @Test
    void sameKeyWithDifferentDetailsIs422() {
        given(paymentService.createPayment(any())).willThrow(new IdempotencyKeyReusedException());

        var response = post(VALID_BODY);

        assertThat(response).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(response).bodyJson().extractingPath(JSON_TITLE).isEqualTo(TITLE_IDEMPOTENCY_KEY_REUSED);
        assertThat(response).bodyJson().extractingPath(JSON_DETAIL).isEqualTo(MSG_IDEMPOTENCY_KEY_REUSED);
    }

    @Test
    void repeatedIdempotencyKeyHeaderIs400() {
        var response = mvc.post().uri(PAYMENTS_V1)
                .header(HEADER_IDEMPOTENCY_KEY, IDEMPOTENCY_KEY, IDEMPOTENCY_KEY)
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_BODY)
                .exchange();

        assertThat(response).hasStatus(HttpStatus.BAD_REQUEST)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(response).bodyJson().extractingPath(JSON_DETAIL)
                .isEqualTo(MSG_HEADER_SENT_MORE_THAN_ONCE.formatted(HEADER_IDEMPOTENCY_KEY));
        then(paymentService).should(never()).createPayment(any());
    }

    @Test
    void singleKeyContainingCommaIsAccepted() {
        given(paymentService.createPayment(any())).willReturn(new CreatePaymentResult(payment, true));

        assertThat(post(VALID_BODY, KEY_WITH_COMMA)).hasStatus(HttpStatus.CREATED);
        then(paymentService).should().createPayment(new CreatePaymentCommand(
                new IdempotencyKey(KEY_WITH_COMMA), new BigDecimal(AMOUNT), EUR,
                DEBTOR_ACCOUNT, CREDITOR_ACCOUNT));
    }

    @Test
    void missingIdempotencyKeyIs400() {
        var response = mvc.post().uri(PAYMENTS_V1)
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_BODY)
                .exchange();

        assertThat(response).hasStatus(HttpStatus.BAD_REQUEST)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(response).bodyJson().extractingPath(JSON_DETAIL).asString().contains(HEADER_IDEMPOTENCY_KEY);
        then(paymentService).should(never()).createPayment(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {BLANK_KEY, KEY_WITH_SPACE})
    void invalidIdempotencyKeyIs400(String key) {
        var response = post(VALID_BODY, key);

        assertThat(response).hasStatus(HttpStatus.BAD_REQUEST)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(response).bodyJson().extractingPath(JSON_TITLE).isEqualTo(TITLE_INVALID_PAYMENT);
        then(paymentService).should(never()).createPayment(any());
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
                .header(HEADER_IDEMPOTENCY_KEY, IDEMPOTENCY_KEY)
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_BODY)
                .exchange();

        assertThat(response).hasStatus(HttpStatus.BAD_REQUEST);
        then(paymentService).should(never()).createPayment(any());
    }

    private MvcTestResult post(String body) {
        return post(body, IDEMPOTENCY_KEY);
    }

    private MvcTestResult post(String body, String idempotencyKey) {
        return mvc.post().uri(PAYMENTS_V1)
                .header(HEADER_IDEMPOTENCY_KEY, idempotencyKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
                .exchange();
    }
}

package andrey.dev.paymentservice;

import andrey.dev.paymentservice.client.ExternalAPIClient;
import andrey.dev.paymentservice.entity.Payment;
import andrey.dev.paymentservice.entity.dto.CreatePaymentEvent;
import andrey.dev.paymentservice.entity.dto.payment.PaymentDto;
import andrey.dev.paymentservice.entity.dto.payment.PaymentRequest;
import andrey.dev.paymentservice.enums.Status;
import andrey.dev.paymentservice.repository.PaymentRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Date;
import java.util.Random;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest()
@AutoConfigureMockMvc
@Testcontainers
class PaymentIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:15")
                    .withDatabaseName("testdb")
                    .withUsername("test")
                    .withPassword("test");

    @MockitoBean
    private KafkaTemplate<String, CreatePaymentEvent> kafkaTemplate;

    @MockitoBean
    private ExternalAPIClient externalAPIClient;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);

        registry.add("jwt.public-key", () ->
                "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEApw5dWa07cGpJTTaWKTa4SMBAeMN72yolL6iXU1UrcLR/RQL9NgZW82tsnwKhSBh6Tv6VUdlSinChactldvqO18fRdnji7I9z4I3XcjZ3C7w5e2CC+acDxQK+2p8bs5Y/YdAp2ZJk1NPgYR8i1fa0JStEV4xxBwSldyfbywpOYOoiaQcG4C/n/+axqpyAaajSycQRgCGuSO9a1/JxoRN2prGPanfcFGpGxVB5HA7k1hIVmXMkVgyujpRddVgHrANe92R0zDHwNbaT9dgBjFX9MrGYufTOCafZWKv4GVUrr1ZGEwcAhlM+FBNMes7HBYMHcgbHx8hBen7+PpedgEEV5wIDAQAB");

        registry.add("external.service.url", () -> "http://localhost:8088");

    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private String jwtToken;

    private static final String PRIVATE_KEY =
            "MIIEvgIBADANBgkqhkiG9w0BAQEFAASCBKgwggSkAgEAAoIBAQCnDl1ZrTtwaklNNpYpNrhIwEB4w3vbKiUvqJdTVStwtH9FAv02Blbza2yfAqFIGHpO/pVR2VKKcKFpy2V2+o7Xx9F2eOLsj3PgjddyNncLvDl7YIL5pwPFAr7anxuzlj9h0CnZkmTU0+BhHyLV9rQlK0RXjHEHBKV3J9vLCk5g6iJpBwbgL+f/5rGqnIBpqNLJxBGAIa5I71rX8nGhE3amsY9qd9wUakbFUHkcDuTWEhWZcyRWDK6OlF11WAesA173ZHTMMfA1tpP12AGMVf0ysZi59M4Jp9lYq/gZVSuvVkYTBwCGUz4UE0x6zscFgwdyBsfHyEF6fv4+l52AQRXnAgMBAAECggEAFKhKEtTBDN2XwtyFJQOHNjfPwR8rKabEgmgujjdx77XiJv5/oTaXefJGtEL2/ptIRIxmmoBtHIFg9FwaZ+QD1dr3o9a++NGkWpgvlAf4IJNd6Eu+5nAonyv/vbj/C+4AWHANPMJFhavNizT2cc7X5+C5yrmrIFsKuvlKzIixuHoH3RTpUD6vJzB7Jyzlb02/ZcdPgpwS5DowKoNoh4JubU1b6G3KK0Qm2BvzvvVsbgf/e9s0+OuZotcS4SmVLXHncFSi1YxqSo6b010z4HQ3+bzyRkO/+GpBwHYHy3jABezGwHCxBwrj74OsN2e3oUSa6vewoE5D6OKWhQtN6szgQQKBgQDnxIPkc5Y29C52GGmLy+Kf5MjztdSXY5BHJbWEHHYfX7N/+u6MIMJ4gRvCaN9IE7QJzBmUFckdbZt45rQgzkZ4XzupeTTYXgvlqbjR7L0WSMud77waP7M09SsRfUYem0O5jy9IhEmJhNaPrxV2IQtN8xElbpOHERnvN6OpHSR0hQKBgQC4hcht0rJ6BWnRMGWbBcrJ6A3nJKjnYEhyUNR15EzKRVtGF4m8VUGkbxQ+kYm5daeqIeyeBRxQvF6OX78/WNbGroWxem+T9TS208wRHnUAwU77clbUw1CP1TtlbMivnaZ98gs56WacORLr9MrIpenRxSG+58WnO3K5XlWpZAjSewKBgHXFQBgYPB6Umf9cjFWDNxd01EAzB2IeL7RXjxMgu01Z/gZsZkdCZk+Bm6+ARuWDTZsk4WKEZ3vStIwM/z8kUl7cVZ7afmXr9DOxuL7Dg5oNR5prtbPI5rFkW4w5kiX/U7y465f30L5WiAjfORKb2/iyKOZSeBjMMdeC+GD49AtZAoGBAIvcw8YSnTuGHOX1xB4T7tjJrrgT/n6aaW9UuyW87UOn/H4NW1ZIXSARHgwq7nSHrJV1b097WjIMBbPu+Rw/71PbdvTGdAp3IwStVxFmv5LZ807+JLjSbp8HJiVDpn4OheMS8tVrh15EmIYHHymlMKzSujhkn1mZ4uSEj3N8on8/AoGBAJe+Otph15eFzxQx+32pvpkMzsPmSvW8FfOpbLJ69M1koRO6Sq2TKxXkg68X7IyPB+sJrw7yKe8Hg/SX+w64Y1347MbcOxwQN9hlZE3bVFb97tntLbd/AGx61dHzvNnmjBhhK8db6f0yCzQ/wE19S3rkjCEyJpumH6FvwQ6iG1BJ";

    private PrivateKey getPrivateKey() throws Exception {
        byte[] bytes = Base64.getDecoder().decode(PRIVATE_KEY);
        return KeyFactory.getInstance("RSA")
                .generatePrivate(new PKCS8EncodedKeySpec(bytes));
    }

    private String generateToken(Long userId, String role) throws Exception {
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("role", role)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 3600000))
                .signWith(getPrivateKey(), Jwts.SIG.RS256)
                .compact();
    }

    @BeforeEach
    void setUp() throws Exception {

        paymentRepository.deleteAll();

        jwtToken = generateToken(1L, "ADMIN");

        Random random = new Random();

        when(externalAPIClient.getExternalAIP()).thenReturn(random.nextInt());

        RecordMetadata metadata = new RecordMetadata(
                new TopicPartition("create-payment", 0),
                0, 0, 0, 0, 0);
        SendResult<String, CreatePaymentEvent> sendResult =
                new SendResult<>(new ProducerRecord<>("create-payment", null), metadata);

        when(kafkaTemplate.send(anyString(), anyString(), any(CreatePaymentEvent.class)))
                .thenReturn(CompletableFuture.completedFuture(sendResult));

    }

    @Test
    void shouldCreatePayment() throws Exception {

        PaymentRequest request = new PaymentRequest();
        request.setUserId(1L);
        request.setOrderId(100L);
        request.setStatus(Status.COMPLETED);
        request.setPaymentAmount(BigDecimal.valueOf(250));
        request.setTimestamp(LocalDateTime.now());

        MvcResult result = mockMvc.perform(post("/api/v1/payments")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(1))
                .andExpect(jsonPath("$.orderId").value(100))
                .andExpect(jsonPath("$.paymentAmount").value(250))
                .andReturn();

        PaymentDto response = objectMapper.readValue(
                result.getResponse().getContentAsString(),
                PaymentDto.class);

        assertThat(response.getId()).isNotNull();
        assertThat(response.getUserId()).isEqualTo(1L);
        assertThat(response.getOrderId()).isEqualTo(100L);
    }

    @Test
    void shouldReturnPaymentById() throws Exception {

        Payment payment = new Payment();
        payment.setUserId(1L);
        payment.setOrderId(100L);
        payment.setPaymentAmount(BigDecimal.valueOf(500));
        payment.setStatus(Status.COMPLETED);
        payment.setTimestamp(LocalDateTime.now());

        Payment saved = paymentRepository.save(payment);

        MvcResult result = mockMvc.perform(
                        get("/api/v1/payments/{id}", saved.getId())
                                .header("Authorization", "Bearer " + jwtToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(saved.getId()))
                .andExpect(jsonPath("$.userId").value(1))
                .andExpect(jsonPath("$.orderId").value(100))
                .andExpect(jsonPath("$.paymentAmount").value(500))
                .andReturn();

        PaymentDto dto = objectMapper.readValue(
                result.getResponse().getContentAsString(),
                PaymentDto.class);

        assertThat(dto.getId()).isEqualTo(saved.getId());
    }

    @Test
    void shouldReturn404WhenPaymentNotFound() throws Exception {

        mockMvc.perform(
                        get("/api/v1/payments/{id}", 99999L)
                                .header("Authorization", "Bearer " + jwtToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturnAllPayments() throws Exception {

        for (int i = 0; i < 5; i++) {
            Payment payment = new Payment();
            payment.setUserId(1L);
            payment.setOrderId((long) i);
            payment.setPaymentAmount(BigDecimal.valueOf(100 + i));
            payment.setStatus(Status.COMPLETED);
            payment.setTimestamp(LocalDateTime.now());
            paymentRepository.save(payment);
        }

        mockMvc.perform(get("/api/v1/payments")
                        .header("Authorization", "Bearer " + jwtToken)
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(5))
                .andExpect(jsonPath("$.totalElements").value(5));
    }

    @Test
    void shouldReturnPaymentsByUserId() throws Exception {

        for (int i = 0; i < 3; i++) {
            Payment payment = new Payment();
            payment.setUserId(1L);
            payment.setOrderId((long) i);
            payment.setPaymentAmount(BigDecimal.valueOf(100));
            payment.setStatus(Status.COMPLETED);
            payment.setTimestamp(LocalDateTime.now());
            paymentRepository.save(payment);
        }

        Payment payment = new Payment();
        payment.setUserId(2L);
        payment.setOrderId(999L);
        payment.setPaymentAmount(BigDecimal.valueOf(300));
        payment.setStatus(Status.COMPLETED);
        payment.setTimestamp(LocalDateTime.now());
        paymentRepository.save(payment);

        mockMvc.perform(get("/api/v1/payments/users/{userId}", 1L)
                        .header("Authorization", "Bearer " + jwtToken)
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(3))
                .andExpect(jsonPath("$.content[0].userId").value(1));
    }

    @Test
    void shouldReturnPaymentsByOrderId() throws Exception {

        Payment payment1 = new Payment();
        payment1.setUserId(1L);
        payment1.setOrderId(500L);
        payment1.setPaymentAmount(BigDecimal.valueOf(100));
        payment1.setStatus(Status.COMPLETED);
        payment1.setTimestamp(LocalDateTime.now());
        paymentRepository.save(payment1);

        Payment payment2 = new Payment();
        payment2.setUserId(2L);
        payment2.setOrderId(500L);
        payment2.setPaymentAmount(BigDecimal.valueOf(200));
        payment2.setStatus(Status.CANCELLED);
        payment2.setTimestamp(LocalDateTime.now());
        paymentRepository.save(payment2);

        Payment payment3 = new Payment();
        payment3.setUserId(3L);
        payment3.setOrderId(999L);
        payment3.setPaymentAmount(BigDecimal.valueOf(300));
        payment3.setStatus(Status.COMPLETED);
        payment3.setTimestamp(LocalDateTime.now());
        paymentRepository.save(payment3);

        mockMvc.perform(get("/api/v1/payments/orders/{orderId}", 500L)
                        .header("Authorization", "Bearer " + jwtToken)
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].orderId").value(500));
    }

    @Test
    void shouldReturnSumByUserId() throws Exception {

        LocalDateTime now = LocalDateTime.now();

        Payment payment1 = new Payment();
        payment1.setUserId(1L);
        payment1.setOrderId(1L);
        payment1.setPaymentAmount(BigDecimal.valueOf(100));
        payment1.setStatus(Status.COMPLETED);
        payment1.setTimestamp(now.minusHours(1));
        paymentRepository.save(payment1);

        Payment payment2 = new Payment();
        payment2.setUserId(1L);
        payment2.setOrderId(2L);
        payment2.setPaymentAmount(BigDecimal.valueOf(250));
        payment2.setStatus(Status.COMPLETED);
        payment2.setTimestamp(now.minusMinutes(10));
        paymentRepository.save(payment2);

        mockMvc.perform(get("/api/v1/payments/sum/{userId}", 1L)
                        .header("Authorization", "Bearer " + jwtToken)
                        .param("start", now.minusDays(1).toString())
                        .param("end", now.plusDays(1).toString()))
                .andExpect(status().isOk())
                .andExpect(content().string("350.00"));
    }

    @Test
    void shouldReturnSumWithRange() throws Exception {

        LocalDateTime now = LocalDateTime.now();

        Payment payment1 = new Payment();
        payment1.setUserId(1L);
        payment1.setOrderId(1L);
        payment1.setPaymentAmount(BigDecimal.valueOf(150));
        payment1.setStatus(Status.COMPLETED);
        payment1.setTimestamp(now.minusHours(2));
        paymentRepository.save(payment1);

        Payment payment2 = new Payment();
        payment2.setUserId(2L);
        payment2.setOrderId(2L);
        payment2.setPaymentAmount(BigDecimal.valueOf(200));
        payment2.setStatus(Status.COMPLETED);
        payment2.setTimestamp(now.minusHours(1));
        paymentRepository.save(payment2);

        mockMvc.perform(get("/api/v1/payments/sum")
                        .header("Authorization", "Bearer " + jwtToken)
                        .param("start", now.minusDays(1).toString())
                        .param("end", now.plusDays(1).toString()))
                .andExpect(status().isOk())
                .andExpect(content().string("350.00"));
    }

    @Test
    void shouldReturnEmptyPageWhenNoPaymentsFound() throws Exception {

        mockMvc.perform(get("/api/v1/payments")
                        .header("Authorization", "Bearer " + jwtToken)
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void shouldReturn404ForUnknownPayment() throws Exception {

        mockMvc.perform(get("/api/v1/payments/999999")
                        .header("Authorization", "Bearer " + jwtToken))
                .andExpect(status().isNotFound());
    }
}
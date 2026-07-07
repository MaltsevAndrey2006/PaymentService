package andrey.dev.paymentservice.service;

import andrey.dev.paymentservice.entity.Payment;
import andrey.dev.paymentservice.entity.dto.CreatePaymentEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.UUID;

@RequiredArgsConstructor
@Component
@Slf4j
public class PaymentEventProducer {

    private final KafkaTemplate<String, CreatePaymentEvent> kafkaTemplate;

    private static final String TOPIC = "create-payment";

    public void sendPaymentEvent(Payment payment) {

        CreatePaymentEvent event = CreatePaymentEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .orderId(payment.getOrderId())
                .userId(payment.getUserId())
                .paymentAmount(payment.getPaymentAmount())
                .status(payment.getStatus().name())
                .timestamp(payment.getTimestamp())
                .eventTime(LocalDateTime.now())
                .build();


        kafkaTemplate.send(TOPIC, String.valueOf(payment.getOrderId()), event)
                .whenComplete((result, ex) -> {
                    if (ex == null) {
                        log.info("Event sent successfully! Offset: {}, Partition: {}",
                                result.getRecordMetadata().offset(),
                                result.getRecordMetadata().partition());
                    } else {
                        log.error("Failed to send event: {}", ex.getMessage(), ex);
                    }
                });

        log.info("Event queued for sending (async)");
    }
}

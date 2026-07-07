package andrey.dev.paymentservice.entity.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
public class CreatePaymentEvent {

    private String eventId;

    private Long paymentId;

    private Long orderId;

    private Long userId;

    private BigDecimal paymentAmount;

    private String status;

    private LocalDateTime timestamp;

    private LocalDateTime eventTime;

}

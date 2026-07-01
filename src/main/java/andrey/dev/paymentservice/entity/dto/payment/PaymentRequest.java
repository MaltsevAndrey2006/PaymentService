package andrey.dev.paymentservice.entity.dto.payment;

import andrey.dev.paymentservice.enums.Status;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class PaymentRequest {

    private Long userId;

    private Long orderId;

    private Status status;

    private BigDecimal paymentAmount;

    private LocalDateTime timestamp;

}

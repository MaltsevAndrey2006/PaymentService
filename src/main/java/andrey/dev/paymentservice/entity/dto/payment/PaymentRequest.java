package andrey.dev.paymentservice.entity.dto.payment;

import andrey.dev.paymentservice.enums.Status;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class PaymentRequest {

    @NotNull
    private Long userId;

    @NotNull
    private Long orderId;

    private Status status;

    @PositiveOrZero
    private BigDecimal paymentAmount;

    private LocalDateTime timestamp;

}

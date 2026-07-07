package andrey.dev.paymentservice.entity.dto.payment;

import andrey.dev.paymentservice.enums.Status;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class PaymentRequest {

    @NotBlank
    private Long userId;

    @NotBlank
    private Long orderId;

    @NotNull
    private Status status;

    @PositiveOrZero
    private BigDecimal paymentAmount;
    
    private LocalDateTime timestamp;

}

package andrey.dev.paymentservice.mapper;

import andrey.dev.paymentservice.entity.Payment;
import andrey.dev.paymentservice.entity.dto.payment.PaymentDto;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface PaymentDtoMapper {
    
    PaymentDto toPaymentDto(Payment payment);
}

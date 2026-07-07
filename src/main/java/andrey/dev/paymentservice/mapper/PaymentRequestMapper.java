package andrey.dev.paymentservice.mapper;

import andrey.dev.paymentservice.entity.Payment;
import andrey.dev.paymentservice.entity.dto.payment.PaymentRequest;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface PaymentRequestMapper {

    Payment toPayment(PaymentRequest paymentRequest);
}

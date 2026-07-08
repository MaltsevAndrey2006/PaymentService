package andrey.dev.paymentservice.service;

import andrey.dev.paymentservice.entity.Payment;
import andrey.dev.paymentservice.entity.dto.payment.PaymentDto;
import andrey.dev.paymentservice.entity.dto.payment.PaymentRequest;
import andrey.dev.paymentservice.enums.Status;
import andrey.dev.paymentservice.exception.PaymentNotFoundException;
import andrey.dev.paymentservice.mapper.PaymentDtoMapper;
import andrey.dev.paymentservice.mapper.PaymentRequestMapper;
import andrey.dev.paymentservice.repository.PaymentRepository;
import andrey.dev.paymentservice.utils.UserUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Random;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentDtoMapper paymentDtoMapper;
    private final PaymentRequestMapper paymentRequestMapper;
    private final UserUtils userUtils;
    private final ExternalAPIClientService externalAPIClientService;

    private final PaymentEventProducer eventProducer;
    private final Random random = new Random();

    public PaymentDto getPaymentById(Long id) {
        return paymentRepository.findById(id).map(paymentDtoMapper::toPaymentDto).orElseThrow(PaymentNotFoundException::new);
    }

    public Page<PaymentDto> getAllPayments(Pageable pageable) {
        return paymentRepository.findAll(pageable).map(paymentDtoMapper::toPaymentDto);
    }

    public Page<PaymentDto> getPaymentsByUserId(Long userId, Pageable pageable) {
        return paymentRepository.findByUserId(userId, pageable).map(paymentDtoMapper::toPaymentDto);
    }

    public Page<PaymentDto> getPaymentsByOrderId(Long orderId, Pageable pageable) {
        return paymentRepository.findByOrderId(orderId, pageable).map(paymentDtoMapper::toPaymentDto);
    }

    public BigDecimal getSumByUserId(Long userId, LocalDateTime start, LocalDateTime end) {
        userUtils.checkAccessToUser(userId);
        return paymentRepository.sumByUserIdAndDateRange(userId, start, end);
    }

    public BigDecimal getSumWithRange(LocalDateTime start, LocalDateTime end) {
        return paymentRepository.sumDateRange(start, end);
    }

    public PaymentDto createPayment(PaymentRequest paymentRequest) {

        userUtils.checkAccessToUser(paymentRequest.getUserId());

        int randomNumber = externalAPIClientService.getRandom();

        Status status = (randomNumber % 2 == 0) ? Status.COMPLETED : Status.CANCELLED;

        Payment payment = paymentRequestMapper.toPayment(paymentRequest);

        payment.setStatus(status);

        Payment savedPayment = paymentRepository.save(payment);

        eventProducer.sendPaymentEvent(savedPayment);

        return paymentDtoMapper.toPaymentDto(savedPayment);
    }

}

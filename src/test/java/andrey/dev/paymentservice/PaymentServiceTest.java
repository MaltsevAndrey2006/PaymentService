package andrey.dev.paymentservice;

import andrey.dev.paymentservice.entity.Payment;
import andrey.dev.paymentservice.entity.dto.payment.PaymentDto;
import andrey.dev.paymentservice.entity.dto.payment.PaymentRequest;
import andrey.dev.paymentservice.enums.Status;
import andrey.dev.paymentservice.exception.PaymentNotFoundException;
import andrey.dev.paymentservice.mapper.PaymentDtoMapper;
import andrey.dev.paymentservice.mapper.PaymentRequestMapper;
import andrey.dev.paymentservice.repository.PaymentRepository;
import andrey.dev.paymentservice.service.ExternalAPIClientService;
import andrey.dev.paymentservice.service.PaymentEventProducer;
import andrey.dev.paymentservice.service.PaymentService;
import andrey.dev.paymentservice.utils.UserUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private PaymentDtoMapper paymentDtoMapper;

    @Mock
    private PaymentRequestMapper paymentRequestMapper;

    @Mock
    private UserUtils userUtils;

    @Mock
    private PaymentEventProducer eventProducer;

    @Mock
    private ExternalAPIClientService externalAPIClientService;

    @InjectMocks
    private PaymentService paymentService;

    private Payment payment;
    private PaymentDto paymentDto;
    private PaymentRequest paymentRequest;

    @BeforeEach
    void setUp() {
        payment = new Payment();
        payment.setId(1L);
        payment.setUserId(1L);
        payment.setOrderId(10L);
        payment.setPaymentAmount(BigDecimal.valueOf(100));
        payment.setStatus(Status.COMPLETED);

        paymentDto = new PaymentDto();
        paymentDto.setId(1L);

        paymentRequest = new PaymentRequest();
        paymentRequest.setUserId(1L);
        paymentRequest.setOrderId(10L);
        paymentRequest.setPaymentAmount(BigDecimal.valueOf(100));
    }

    @Test
    void shouldGetPaymentByIdSuccessfully() {
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));
        when(paymentDtoMapper.toPaymentDto(payment)).thenReturn(paymentDto);

        PaymentDto result = paymentService.getPaymentById(1L);

        assertEquals(paymentDto, result);
        verify(paymentRepository).findById(1L);
        verify(paymentDtoMapper).toPaymentDto(payment);
    }

    @Test
    void shouldThrowExceptionWhenPaymentNotFound() {
        when(paymentRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(PaymentNotFoundException.class,
                () -> paymentService.getPaymentById(999L));

        verify(paymentRepository).findById(999L);
        verify(paymentDtoMapper, never()).toPaymentDto(any());
    }

    @Test
    void shouldGetAllPayments() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Payment> page = new PageImpl<>(List.of(payment));

        when(paymentRepository.findAll(pageable)).thenReturn(page);
        when(paymentDtoMapper.toPaymentDto(any())).thenReturn(paymentDto);

        Page<PaymentDto> result = paymentService.getAllPayments(pageable);

        assertEquals(1, result.getContent().size());
        verify(paymentRepository).findAll(pageable);
    }

    @Test
    void shouldGetPaymentsByUserId() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Payment> page = new PageImpl<>(List.of(payment));

        when(paymentRepository.findByUserId(1L, pageable)).thenReturn(page);
        when(paymentDtoMapper.toPaymentDto(any())).thenReturn(paymentDto);

        paymentService.getPaymentsByUserId(1L, pageable);

        verify(paymentRepository).findByUserId(1L, pageable);
    }

    @Test
    void shouldGetPaymentsByOrderId() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Payment> page = new PageImpl<>(List.of(payment));

        when(paymentRepository.findByOrderId(10L, pageable)).thenReturn(page);
        when(paymentDtoMapper.toPaymentDto(any())).thenReturn(paymentDto);

        paymentService.getPaymentsByOrderId(10L, pageable);

        verify(paymentRepository).findByOrderId(10L, pageable);
    }

    @Test
    void shouldReturnSumByUserId() {
        LocalDateTime start = LocalDateTime.now().minusDays(1);
        LocalDateTime end = LocalDateTime.now();

        doNothing().when(userUtils).checkAccessToUser(1L);

        when(paymentRepository.sumByUserIdAndDateRange(
                1L, start, end))
                .thenReturn(BigDecimal.valueOf(500));

        BigDecimal result =
                paymentService.getSumByUserId(1L, start, end);

        assertEquals(BigDecimal.valueOf(500), result);

        verify(userUtils).checkAccessToUser(1L);
        verify(paymentRepository)
                .sumByUserIdAndDateRange(1L, start, end);
    }

    @Test
    void shouldReturnSumWithRange() {
        LocalDateTime start = LocalDateTime.now().minusDays(1);
        LocalDateTime end = LocalDateTime.now();

        when(paymentRepository.sumDateRange(start, end))
                .thenReturn(BigDecimal.valueOf(1000));

        BigDecimal result =
                paymentService.getSumWithRange(start, end);

        assertEquals(BigDecimal.valueOf(1000), result);

        verify(paymentRepository).sumDateRange(start, end);
    }

    @Test
    void shouldCreatePaymentSuccessfully() {

        doNothing().when(userUtils).checkAccessToUser(1L);

        when(paymentRequestMapper.toPayment(paymentRequest))
                .thenReturn(payment);

        when(paymentRepository.save(any(Payment.class)))
                .thenReturn(payment);

        when(paymentDtoMapper.toPaymentDto(payment))
                .thenReturn(paymentDto);
        when(externalAPIClientService.getRandom()).thenReturn(2);
        PaymentDto result =
                paymentService.createPayment(paymentRequest);

        assertEquals(paymentDto, result);

        verify(userUtils).checkAccessToUser(1L);
        verify(paymentRequestMapper).toPayment(paymentRequest);
        verify(paymentRepository).save(any(Payment.class));
        verify(eventProducer).sendPaymentEvent(payment);
        verify(paymentDtoMapper).toPaymentDto(payment);
    }
}
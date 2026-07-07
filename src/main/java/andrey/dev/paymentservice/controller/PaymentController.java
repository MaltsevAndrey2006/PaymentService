package andrey.dev.paymentservice.controller;

import andrey.dev.paymentservice.entity.dto.payment.PaymentDto;
import andrey.dev.paymentservice.entity.dto.payment.PaymentRequest;
import andrey.dev.paymentservice.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping
    public PaymentDto createPayment(@Valid @RequestBody PaymentRequest paymentRequest) {
        return paymentService.createPayment(paymentRequest);
    }

    @GetMapping("{id}")
    public PaymentDto getPaymentById(@PathVariable Long id) {
        return paymentService.getPaymentById(id);
    }

    @GetMapping
    public Page<PaymentDto> getAllPayments(Pageable pageable) {
        return paymentService.getAllPayments(pageable);
    }

    @GetMapping("users/{userId}")
    public Page<PaymentDto> getPaymentsByUserId(@PathVariable Long userId, Pageable pageable) {
        return paymentService.getPaymentsByUserId(userId, pageable);
    }

    @GetMapping("orders/{orderId}")
    public Page<PaymentDto> getPaymentsByOrderId(@PathVariable Long orderId, Pageable pageable) {
        return paymentService.getPaymentsByOrderId(orderId, pageable);
    }

    @GetMapping("sum/{userId}")
    public BigDecimal getSumByUserId(@PathVariable Long userId, @RequestParam LocalDateTime start, @RequestParam LocalDateTime end) {
        return paymentService.getSumByUserId(userId, start, end);
    }

    @GetMapping("sum")
    public BigDecimal getSumWithRange(@RequestParam LocalDateTime start, @RequestParam LocalDateTime end) {
        return paymentService.getSumWithRange(start, end);
    }


}

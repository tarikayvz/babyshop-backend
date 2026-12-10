package babyshop.payment;

import babyshop.enums.PaymentProviderType;

import babyshop.payment.dto.ProviderInitializeRequest;
import babyshop.payment.dto.ProviderInitializeResult;

import babyshop.payment.dto.ProviderVerifyRequest;
import babyshop.payment.dto.ProviderVerifyResult;

import babyshop.payment.dto.ProviderRefundRequest;
import babyshop.payment.dto.ProviderRefundResult;

public interface PaymentProvider {

    // ==========================================
    // PROVIDER TYPE
    // ==========================================

    PaymentProviderType getType();

    // ==========================================
    // INITIALIZE PAYMENT
    // ==========================================

    ProviderInitializeResult initialize(
            ProviderInitializeRequest request
    );

    // ==========================================
    // VERIFY PAYMENT
    // ==========================================

    ProviderVerifyResult verify(
            ProviderVerifyRequest request
    );

    // ==========================================
    // REFUND PAYMENT
    // ==========================================

    ProviderRefundResult refund(
            ProviderRefundRequest request
    );
}
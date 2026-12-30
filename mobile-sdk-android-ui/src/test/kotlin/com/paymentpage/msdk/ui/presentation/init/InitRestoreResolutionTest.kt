package com.paymentpage.msdk.ui.presentation.init

import com.paymentpage.msdk.core.domain.entities.init.PaymentMethod
import com.paymentpage.msdk.core.domain.entities.init.PaymentMethodType
import com.paymentpage.msdk.core.domain.entities.payment.Payment
import com.paymentpage.msdk.core.domain.entities.payment.PaymentStatus
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Test

class InitRestoreResolutionTest {

    private val finalStatuses = listOf(
        PaymentStatus.ERROR,
        PaymentStatus.DECLINE,
        PaymentStatus.EXPIRED,
        PaymentStatus.SUCCESS
    )

    @Test
    fun `final payment with null method resolves to Restore`() {
        val paymentMethods = listOf(mockPaymentMethod(code = "card"))

        for (status in finalStatuses) {
            val payment = Payment(status = status, method = null)

            assertEquals(
                "Expected Restore for final status $status with method=null",
                RestoredPaymentTarget.Restore,
                resolveRestoredPaymentTarget(payment = payment, paymentMethods = paymentMethods)
            )
            assertEquals(
                "Expected Restore for final status $status with method=null and paymentMethods=null",
                RestoredPaymentTarget.Restore,
                resolveRestoredPaymentTarget(payment = payment, paymentMethods = null)
            )
        }
    }

    @Test
    fun `final payment with missing payment method resolves to Restore`() {
        val paymentMethods = listOf(mockPaymentMethod(code = "card"))

        for (status in finalStatuses) {
            val payment = Payment(status = status, method = "missing_method")

            assertEquals(
                "Expected Restore for final status $status with missing method",
                RestoredPaymentTarget.Restore,
                resolveRestoredPaymentTarget(payment = payment, paymentMethods = paymentMethods)
            )
            assertEquals(
                "Expected Restore for final status $status with empty paymentMethods",
                RestoredPaymentTarget.Restore,
                resolveRestoredPaymentTarget(payment = payment, paymentMethods = emptyList())
            )
        }
    }

    @Test
    fun `non-final payment with missing payment method resolves to MethodNotAvailable`() {
        val paymentMethods = listOf(mockPaymentMethod(code = "card"))
        val paymentWithMissingMethod = Payment(
            status = PaymentStatus.PROCESSING,
            method = "missing_method"
        )
        val paymentWithNullMethod = Payment(
            status = PaymentStatus.PROCESSING,
            method = null
        )

        assertEquals(
            RestoredPaymentTarget.MethodNotAvailable("missing_method"),
            resolveRestoredPaymentTarget(
                payment = paymentWithMissingMethod,
                paymentMethods = paymentMethods
            )
        )
        assertEquals(
            RestoredPaymentTarget.MethodNotAvailable("missing_method"),
            resolveRestoredPaymentTarget(
                payment = paymentWithMissingMethod,
                paymentMethods = null
            )
        )
        assertEquals(
            RestoredPaymentTarget.MethodNotAvailable(null),
            resolveRestoredPaymentTarget(
                payment = paymentWithNullMethod,
                paymentMethods = paymentMethods
            )
        )
    }

    @Test
    fun `aps payment with matching payment method resolves to RestoreAps`() {
        val apsMethod = mockPaymentMethod(code = "aps_method")
        val paymentMethods = listOf(mockPaymentMethod(code = "card"), apsMethod)
        val payment = Payment(
            status = PaymentStatus.PROCESSING,
            method = "aps_method",
            paymentMethodType = PaymentMethodType.APS
        )

        assertEquals(
            RestoredPaymentTarget.RestoreAps(apsMethod),
            resolveRestoredPaymentTarget(payment = payment, paymentMethods = paymentMethods)
        )
    }

    @Test
    fun `card payment with matching payment method resolves to Restore`() {
        val cardMethod = mockPaymentMethod(code = "card")
        val paymentMethods = listOf(cardMethod, mockPaymentMethod(code = "aps_method"))
        val payment = Payment(
            status = PaymentStatus.PROCESSING,
            method = "card",
            paymentMethodType = PaymentMethodType.CARD
        )

        assertEquals(
            RestoredPaymentTarget.Restore,
            resolveRestoredPaymentTarget(payment = payment, paymentMethods = paymentMethods)
        )
    }

    private fun mockPaymentMethod(code: String): PaymentMethod =
        mockk(relaxed = true) {
            every { this@mockk.code } returns code
        }
}

package com.paymentpage.msdk.ui.presentation.init

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.paymentpage.msdk.core.base.ErrorCode
import com.paymentpage.msdk.core.domain.entities.init.PaymentMethod
import com.paymentpage.msdk.core.domain.entities.init.PaymentMethodType
import com.paymentpage.msdk.core.domain.entities.payment.Payment
import com.paymentpage.msdk.ui.LocalInitViewModel
import com.paymentpage.msdk.ui.LocalMainViewModel
import com.paymentpage.msdk.ui.LocalPaymentMethodsViewModel
import com.paymentpage.msdk.ui.LocalPaymentOptions
import com.paymentpage.msdk.ui.SDKActionType
import com.paymentpage.msdk.ui.base.ErrorResult
import com.paymentpage.msdk.ui.navigation.Navigator
import com.paymentpage.msdk.ui.navigation.Route
import com.paymentpage.msdk.ui.presentation.main.restoreAps
import com.paymentpage.msdk.ui.presentation.main.restorePayment
import com.paymentpage.msdk.ui.presentation.main.screens.paymentMethods.models.UIPaymentMethod
import com.paymentpage.msdk.ui.utils.extensions.stringResourceIdFromStringName
import com.paymentpage.msdk.ui.views.common.SDKFooter
import com.paymentpage.msdk.ui.views.common.SDKScaffold
import com.paymentpage.msdk.ui.views.shimmer.ShimmerAnimatedItem
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.onEach


internal sealed interface RestoredPaymentTarget {
    data class RestoreAps(val paymentMethod: PaymentMethod) : RestoredPaymentTarget
    object Restore : RestoredPaymentTarget
    data class MethodNotAvailable(val methodCode: String?) : RestoredPaymentTarget
}

internal fun resolveRestoredPaymentTarget(
    payment: Payment,
    paymentMethods: List<PaymentMethod>?
): RestoredPaymentTarget {
    val paymentMethod = paymentMethods?.find { it.code == payment.method }
    return if (paymentMethod == null) {
        if (payment.status?.isFinal == true) {
            RestoredPaymentTarget.Restore
        } else {
            RestoredPaymentTarget.MethodNotAvailable(payment.method)
        }
    } else if (payment.paymentMethodType == PaymentMethodType.APS) {
        RestoredPaymentTarget.RestoreAps(paymentMethod)
    } else {
        RestoredPaymentTarget.Restore
    }
}

@Composable
internal fun InitScreen(
    actionType: SDKActionType,
    navigator: Navigator,
    onCancel: () -> Unit,
    onError: (ErrorResult, Boolean) -> Unit
) {
    BackHandler(true) { onCancel() }

    setupStateListener(actionType = actionType, navigator = navigator, onError = onError)
    Content(
        actionType = actionType,
        onCancel = onCancel
    )
}

@Composable
private fun setupStateListener(
    actionType: SDKActionType,
    navigator: Navigator,
    onError: (ErrorResult, Boolean) -> Unit,
) {
    val initViewModel = LocalInitViewModel.current
    val mainViewModel = LocalMainViewModel.current
    val paymentMethodsViewModel = LocalPaymentMethodsViewModel.current
    val paymentOptions = LocalPaymentOptions.current

    LaunchedEffect(Unit) {
        initViewModel.loadInit()
        initViewModel.state.onEach {
            when {
                it.error != null -> onError(it.error, true)
                it.isInitLoaded -> {
                    paymentMethodsViewModel.updatePaymentMethods(
                        actionType = actionType,
                        paymentMethods = it.paymentMethods,
                        savedAccounts = it.savedAccounts,
                        isSaleWithToken = paymentOptions.paymentInfo.token != null
                    )
                    navigator.navigateTo(Route.Main)
                }
                it.payment != null -> {
                    when (val target = resolveRestoredPaymentTarget(it.payment, it.paymentMethods)) {
                        is RestoredPaymentTarget.MethodNotAvailable -> {
                            onError(
                                ErrorResult(
                                    code = ErrorCode.PAYMENT_METHOD_NOT_AVAILABLE,
                                    "Payment method ${target.methodCode} does not found"
                                ), true
                            )
                        }
                        is RestoredPaymentTarget.RestoreAps -> {
                            val paymentMethod = target.paymentMethod
                            navigator.navigateTo(Route.RestoreAps)
                            paymentMethodsViewModel.setCurrentMethod(
                                UIPaymentMethod.UIApsPaymentMethod(
                                    index = 0,
                                    title = paymentMethod.name ?: paymentMethod.code,
                                    paymentMethod = paymentMethod
                                )
                            )
                            mainViewModel.restoreAps(apsMethod = paymentMethod)
                        }
                        RestoredPaymentTarget.Restore -> {
                            navigator.navigateTo(Route.Restore)
                            mainViewModel.restorePayment()
                        }
                    }
                }

            }
        }.collect()
    }
}


@Composable
private fun Content(
    actionType: SDKActionType,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val paymentOptions = LocalPaymentOptions.current
    val languageCode = paymentOptions.paymentInfo.languageCode

    val screenTitleResourceId = when (actionType) {
        SDKActionType.Sale -> context.stringResourceIdFromStringName("sale_label", languageCode)
        SDKActionType.Tokenize -> context.stringResourceIdFromStringName("tokenize_label", languageCode)
        SDKActionType.Verify -> context.stringResourceIdFromStringName("verify_label", languageCode)
        SDKActionType.Auth -> context.stringResourceIdFromStringName("sale_label", languageCode)
    }

    SDKScaffold(
        title = stringResource(id = screenTitleResourceId),
        scrollableContent = {
            Loading()
            Spacer(modifier = Modifier.size(24.dp))
            SDKFooter(
                isVisiblePrivacyPolicy = false,
                isVisibleCookiePolicy = false
            )
            Spacer(modifier = Modifier.size(25.dp))
            Spacer(
                Modifier.windowInsetsBottomHeight(WindowInsets.ime)
            )
        },
        onClose = onCancel
    )
}

@Composable
private fun Loading(
    range: IntRange = (1..3),
) {
    ShimmerAnimatedItem(
        itemHeight = 150.dp,
        borderRadius = 20.dp
    )
    Spacer(modifier = Modifier.size(10.dp))

    ShimmerAnimatedItem(
        itemHeight = 50.dp,
        borderRadius = 20.dp
    )

    Spacer(modifier = Modifier.size(10.dp))

    ShimmerAnimatedItem(
        itemHeight = 300.dp,
        borderRadius = 20.dp
    )

    Spacer(modifier = Modifier.size(10.dp))
    range.forEach { _ ->
        ShimmerAnimatedItem(
            itemHeight = 50.dp,
            borderRadius = 20.dp
        )
        Spacer(modifier = Modifier.size(10.dp))
    }
}

@Composable
@Preview(showBackground = true, showSystemUi = true)
fun LoadingPreview() {
    Column {
        Loading()
    }
}

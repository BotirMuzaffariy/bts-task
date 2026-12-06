package uz.muzaffariy.btstask.presentation.feature.orderdetails.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import uz.muzaffariy.btstask.presentation.designsystem.BtsCorners
import uz.muzaffariy.btstask.presentation.designsystem.BtsDimens
import uz.muzaffariy.btstask.presentation.designsystem.BtsSpacing
import uz.muzaffariy.btstask.presentation.designsystem.component.BtsAddressBlock
import uz.muzaffariy.btstask.presentation.feature.orderdetails.OrderDetailsMessage
import uz.muzaffariy.btstask.presentation.feature.orderdetails.toStringResource
import uz.muzaffariy.btstask.presentation.model.UiOrderM
import uz.muzaffariy.btstask.resources.Res
import uz.muzaffariy.btstask.resources.common_retry

/** White sheet over the bottom of the map: distance, route status and the two addresses. */
@Composable
internal fun OrderDetailsPanel(
    order: UiOrderM,
    isRouteLoading: Boolean,
    routeMessage: OrderDetailsMessage?,
    onRetryRoute: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = BtsCorners.Radius16, topEnd = BtsCorners.Radius16),
        shadowElevation = BtsDimens.PanelShadowElevation,
    ) {
        Column(
            modifier = Modifier.navigationBarsPadding().padding(BtsSpacing.Space16),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(BtsSpacing.Space12),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(width = BtsDimens.DragHandleWidth, height = BtsDimens.DragHandleHeight)
                        .background(MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(BtsCorners.Radius8)),
            )
            Text(
                text = order.distanceText,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            RouteStatus(isLoading = isRouteLoading, message = routeMessage, onRetry = onRetryRoute)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            BtsAddressBlock(pickup = order.pickup, dropoff = order.dropoff)
        }
    }
}

@Composable
private fun RouteStatus(
    isLoading: Boolean,
    message: OrderDetailsMessage?,
    onRetry: () -> Unit,
) {
    when {
        isLoading ->
            CircularProgressIndicator(
                modifier = Modifier.size(BtsDimens.SmallProgressSize),
                strokeWidth = BtsDimens.SmallProgressStroke,
            )
        message != null ->
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(message.toStringResource()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onRetry) { Text(stringResource(Res.string.common_retry)) }
            }
    }
}

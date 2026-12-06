package uz.muzaffariy.btstask.presentation.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import uz.muzaffariy.btstask.presentation.designsystem.BtsDimens
import uz.muzaffariy.btstask.presentation.designsystem.BtsSpacing
import uz.muzaffariy.btstask.presentation.model.UiAddressM
import uz.muzaffariy.btstask.resources.Res
import uz.muzaffariy.btstask.resources.ic_dropoff_pin
import uz.muzaffariy.btstask.resources.ic_pickup_point

/** Pickup and dropoff addresses joined by a thin vertical connector; shared by the order card and details sheet. */
@Composable
internal fun BtsAddressBlock(
    pickup: UiAddressM,
    dropoff: UiAddressM,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        AddressRow(
            address = pickup,
            icon = Res.drawable.ic_pickup_point,
            iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
            hasConnector = true,
        )
        AddressRow(
            address = dropoff,
            icon = Res.drawable.ic_dropoff_pin,
            iconTint = MaterialTheme.colorScheme.primary,
            hasConnector = false,
        )
    }
}

@Composable
private fun AddressRow(
    address: UiAddressM,
    icon: DrawableResource,
    iconTint: Color,
    hasConnector: Boolean,
) {
    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(BtsDimens.IconSize),
            )
            if (hasConnector) {
                Box(
                    modifier =
                        Modifier
                            .width(BtsDimens.DividerWidth)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.outlineVariant),
                )
            }
        }
        Column(
            modifier =
                Modifier
                    .padding(start = BtsSpacing.Space12)
                    .padding(bottom = if (hasConnector) BtsSpacing.Space12 else BtsDimens.NoElevation),
        ) {
            Text(
                text = address.title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = address.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

package uz.muzaffariy.btstask.presentation.feature.orderdetails.component

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import uz.muzaffariy.btstask.presentation.designsystem.component.BtsTopBar
import uz.muzaffariy.btstask.resources.Res
import uz.muzaffariy.btstask.resources.common_back
import uz.muzaffariy.btstask.resources.ic_arrow_back
import uz.muzaffariy.btstask.resources.order_details_title
import uz.muzaffariy.btstask.resources.order_details_title_with_number

/** Back arrow with "Buyurtma No. ..." ([numberText] is null while the order is not loaded). */
@Composable
internal fun OrderDetailsTopBar(
    numberText: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BtsTopBar(
        title =
            if (numberText == null) {
                stringResource(Res.string.order_details_title)
            } else {
                stringResource(Res.string.order_details_title_with_number, numberText)
            },
        modifier = modifier,
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(Res.drawable.ic_arrow_back),
                    contentDescription = stringResource(Res.string.common_back),
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
        },
    )
}

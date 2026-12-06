package uz.muzaffariy.btstask.presentation.feature.createorder.component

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
import uz.muzaffariy.btstask.resources.create_order_title
import uz.muzaffariy.btstask.resources.ic_arrow_back

/** Back arrow with the screen title. */
@Composable
internal fun CreateOrderTopBar(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BtsTopBar(
        title = stringResource(Res.string.create_order_title),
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

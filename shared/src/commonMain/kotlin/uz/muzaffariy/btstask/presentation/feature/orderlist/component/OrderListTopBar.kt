package uz.muzaffariy.btstask.presentation.feature.orderlist.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import uz.muzaffariy.btstask.presentation.designsystem.component.BtsTopBar
import uz.muzaffariy.btstask.presentation.designsystem.component.BtsTopBarContainer
import uz.muzaffariy.btstask.resources.Res
import uz.muzaffariy.btstask.resources.ic_close
import uz.muzaffariy.btstask.resources.ic_search
import uz.muzaffariy.btstask.resources.order_list_search_close
import uz.muzaffariy.btstask.resources.order_list_search_open
import uz.muzaffariy.btstask.resources.order_list_search_placeholder
import uz.muzaffariy.btstask.resources.order_list_title

/** Title with a search icon that turns into a search field; draws behind the status bar. */
@Composable
internal fun OrderListTopBar(
    query: String,
    isSearchActive: Boolean,
    onSearchOpen: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSearchClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (isSearchActive) {
        BtsTopBarContainer(modifier = modifier) {
            SearchField(query = query, onQueryChange = onQueryChange, onSearchClose = onSearchClose)
        }
        return
    }
    BtsTopBar(
        title = stringResource(Res.string.order_list_title),
        modifier = modifier,
        actions = {
            IconButton(onClick = onSearchOpen) {
                Icon(
                    painter = painterResource(Res.drawable.ic_search),
                    contentDescription = stringResource(Res.string.order_list_search_open),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    )
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearchClose: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
        placeholder = { Text(stringResource(Res.string.order_list_search_placeholder)) },
        trailingIcon = {
            IconButton(onClick = onSearchClose) {
                Icon(
                    painter = painterResource(Res.drawable.ic_close),
                    contentDescription = stringResource(Res.string.order_list_search_close),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        colors =
            TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
    )
}

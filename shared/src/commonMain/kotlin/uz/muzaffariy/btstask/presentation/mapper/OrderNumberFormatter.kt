package uz.muzaffariy.btstask.presentation.mapper

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import uz.muzaffariy.btstask.resources.Res
import uz.muzaffariy.btstask.resources.order_number

/** Order number text from string resources: `No. F15306`. */
@Composable
internal fun orderNumberText(number: String): String = stringResource(Res.string.order_number, number)

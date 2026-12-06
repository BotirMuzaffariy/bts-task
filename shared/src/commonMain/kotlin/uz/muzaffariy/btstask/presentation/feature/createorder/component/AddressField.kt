package uz.muzaffariy.btstask.presentation.feature.createorder.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import uz.muzaffariy.btstask.presentation.designsystem.BtsCorners
import uz.muzaffariy.btstask.presentation.designsystem.BtsDimens
import uz.muzaffariy.btstask.presentation.designsystem.BtsSpacing
import uz.muzaffariy.btstask.presentation.feature.createorder.AddressFieldState
import uz.muzaffariy.btstask.presentation.feature.createorder.toStringResource

/** Labeled outlined field with a green border; shows a spinner while the address is being resolved. */
@Composable
internal fun AddressField(
    label: String,
    field: AddressFieldState,
    onTextChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = BtsSpacing.Space4),
        )
        OutlinedTextField(
            value = field.text,
            onValueChange = onTextChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(BtsCorners.Radius12),
            isError = field.message != null,
            colors =
                OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.primary,
                ),
            trailingIcon =
                if (field.isLoading) {
                    {
                        CircularProgressIndicator(
                            modifier = Modifier.size(BtsDimens.SmallProgressSize),
                            strokeWidth = BtsDimens.SmallProgressStroke,
                        )
                    }
                } else {
                    null
                },
            supportingText = field.message?.let { message -> { Text(stringResource(message.toStringResource())) } },
        )
    }
}

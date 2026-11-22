package com.common.engagement.ui

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.res.stringResource
import com.example.R

@Composable
fun TwoStepRatingDialog(
    appName: String,
    onLaunchStoreReview: () -> Unit,
    onRedirectInternalFeedback: () -> Unit,
    onDismiss: () -> Unit
) {
    var step by remember { mutableStateOf(1) }

    if (step == 1) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(text = stringResource(R.string.rating_dialog_title, appName)) },
            text = { Text(text = stringResource(R.string.rating_dialog_message)) },
            confirmButton = {
                TextButton(onClick = {
                    step = 2
                    onLaunchStoreReview()
                }) {
                    Text(stringResource(R.string.rating_dialog_positive))
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    onRedirectInternalFeedback()
                    onDismiss()
                }) {
                    Text(stringResource(R.string.rating_dialog_negative))
                }
            }
        )
    }
}

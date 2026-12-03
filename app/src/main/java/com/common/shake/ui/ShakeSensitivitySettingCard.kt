package com.common.shake.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import java.util.Locale
import kotlin.math.roundToInt

enum class SensitivityTier(
    @param:StringRes val labelRes: Int,
    @param:StringRes val descriptionRes: Int
) {
    HIGH(R.string.shake_tier_high, R.string.shake_tier_high_desc),
    STANDARD(R.string.shake_tier_standard, R.string.shake_tier_standard_desc),
    LOW(R.string.shake_tier_low, R.string.shake_tier_low_desc)
}

fun classifyGForce(g: Float): SensitivityTier = when {
    g <= 2.0f -> SensitivityTier.HIGH
    g <= 3.0f -> SensitivityTier.STANDARD
    else -> SensitivityTier.LOW
}

@Composable
fun ShakeSensitivitySettingCard(
    isEnabled: Boolean,
    thresholdGForce: Float,
    onEnabledChanged: (Boolean) -> Unit,
    onThresholdChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val tier = remember(thresholdGForce) { classifyGForce(thresholdGForce) }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.shake_card_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = stringResource(R.string.shake_card_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = isEnabled, onCheckedChange = onEnabledChanged)
            }

            if (isEnabled) {
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.shake_sensitivity_label, stringResource(tier.labelRes)),
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = String.format(Locale.getDefault(), "%.1f g", thresholdGForce),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    text = stringResource(tier.descriptionRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Slider(
                    value = thresholdGForce,
                    onValueChange = { onThresholdChanged((it * 10f).roundToInt() / 10f) },
                    valueRange = 1.5f..4.5f,
                    steps = 29,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        R.string.shake_preset_gentle to 1.8f,
                        R.string.shake_preset_normal to 2.5f,
                        R.string.shake_preset_firm to 3.5f
                    ).forEach { (labelRes, value) ->
                        OutlinedButton(
                            onClick = { onThresholdChanged(value) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                        ) {
                            Text(text = stringResource(labelRes), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

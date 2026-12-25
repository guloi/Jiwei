@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.kus.jiwei.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.kus.jiwei.model.ExplanationMode

@Composable
fun ExplanationModeSelector(
    current: ExplanationMode,
    onSelect: (ExplanationMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val modes = ExplanationMode.entries
    SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
        modes.forEachIndexed { index, mode ->
            SegmentedButton(
                selected = current == mode,
                onClick = { onSelect(mode) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                label = { Text(mode.label) },
            )
        }
    }
}

package com.karl.kkcalendar.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.karl.kkcalendar.domain.model.HolidayDayInfo
import com.karl.kkcalendar.domain.model.HolidayMark
import java.time.LocalDate

/**
 * 手动微调某日「休 / 班 / 取消标注 / 恢复官方默认」对话框。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomHolidayDialog(
    date: LocalDate,
    currentInfo: HolidayDayInfo?,
    onDismiss: () -> Unit,
    onSave: (mark: HolidayMark?, note: String) -> Unit
) {
    // null 表示「恢复官方默认」
    var selectedMark by remember(date, currentInfo) {
        mutableStateOf<HolidayMark?>(
            if (currentInfo?.isCustom == true) currentInfo.mark else HolidayMark.REST
        )
    }
    var note by remember(date, currentInfo) {
        mutableStateOf(if (currentInfo?.isCustom == true) currentInfo.name else "")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "微调 ${date.year}年${date.monthValue}月${date.dayOfMonth}日",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "手动设置仅保存在本机，不会被后台自动同步覆盖。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedMark == HolidayMark.REST,
                        onClick = { selectedMark = HolidayMark.REST },
                        label = { Text("标为「休」") }
                    )
                    FilterChip(
                        selected = selectedMark == HolidayMark.WORK,
                        onClick = { selectedMark = HolidayMark.WORK },
                        label = { Text("标为「班」") }
                    )
                    FilterChip(
                        selected = selectedMark == HolidayMark.NONE,
                        onClick = { selectedMark = HolidayMark.NONE },
                        label = { Text("清除标注") }
                    )
                    FilterChip(
                        selected = selectedMark == null,
                        onClick = { selectedMark = null },
                        label = { Text("恢复官方默认") }
                    )
                }

                if (selectedMark == HolidayMark.REST || selectedMark == HolidayMark.WORK) {
                    OutlinedTextField(
                        value = note,
                        onValueChange = { if (it.length <= 16) note = it },
                        label = { Text("备注（可选，如：年假 / 大小周）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(selectedMark, note) }) {
                Text("保存", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}

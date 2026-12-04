package com.example.inspectionlab4

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun Long.formatTime(pattern: String): String =
    SimpleDateFormat(pattern, Locale.SIMPLIFIED_CHINESE).format(Date(this))

@Composable
fun InspectionHistoryScreen(dao: InspectionRecordDao, onOpen: (Long) -> Unit) {
    val records by remember(dao) { dao.observeAll() }.collectAsState(initial = null)
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { Text("历史记录", style = MaterialTheme.typography.headlineMedium) }
        val current = records
        when {
            current == null -> item { Text("正在读取历史记录") }
            current.isEmpty() -> item { Text("暂无巡检记录") }
            else -> current.groupBy { it.recordedAt.formatTime("yyyy年M月d日") }.forEach { (day, entries) ->
                item(key = day) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(day, style = MaterialTheme.typography.titleMedium)
                        AssistChip(onClick = {}, enabled = false, label = { Text("当天行程 · 待接入") })
                    }
                }
                items(entries, key = { it.id }) { record ->
                    Card(onClick = { onOpen(record.id) }, modifier = Modifier.fillMaxWidth().testTag("history_${record.id}")) {
                        ListItem(
                            headlineContent = { Text(record.deviceName) },
                            supportingContent = { Text("${record.location} · ${record.photos().size} 张照片") },
                            trailingContent = { Text("${record.recordedAt.formatTime("HH:mm")}  ›") },
                        )
                    }
                }
            }
        }
    }
}

private sealed interface DetailState {
    data object Loading : DetailState
    data class Loaded(val record: InspectionRecord?) : DetailState
}

@Composable
fun InspectionDetailScreen(dao: InspectionRecordDao, id: Long, onBack: () -> Unit) {
    val detail by key(dao, id) {
        val query = remember {
            dao.observeById(id).map<InspectionRecord?, DetailState> { DetailState.Loaded(it) }
        }
        query.collectAsState(initial = DetailState.Loading)
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        PageHeading("巡检详情", onBack)
        val state = detail
        val item = (state as? DetailState.Loaded)?.record
        if (state == DetailState.Loading) {
            Text("正在读取巡检详情")
        } else if (item == null) {
            Text("未找到该巡检记录")
        } else {
            Text(item.deviceName, style = MaterialTheme.typography.headlineSmall)
            Text("时间  ${item.recordedAt.formatTime("yyyy年M月d日 HH:mm")}")
            Text("地址  ${item.location}")
            if (item.inspectorName.isNotBlank()) Text("巡检员  ${item.inspectorName}")
            HorizontalDivider()
            Text("现场照片", style = MaterialTheme.typography.titleMedium)
            if (item.photos().isEmpty()) Text("暂无照片")
            PhotoStrip(item.photos())
            Text("备注", style = MaterialTheme.typography.titleMedium)
            Text(item.note.ifBlank { "无备注" })
        }
    }
}

internal fun InspectionRecord.photos(): List<String> =
    photoNames.lineSequence().filter(String::isNotBlank).toList()

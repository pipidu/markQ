package cn.sysu.kcb.ui.me

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cn.sysu.kcb.ui.AppViewModel
import cn.sysu.kcb.ui.theme.KcbTopBar
import com.markq.core.PersonRecord

private enum class PeopleSide { Kcb, MarkQ }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeopleScreen(viewModel: AppViewModel, onBack: () -> Unit) {
    val kcbPeople by viewModel.kcbPeople.collectAsStateWithLifecycle()
    val markqPeople by viewModel.markqPeople.collectAsStateWithLifecycle()
    val busy by viewModel.peopleBusy.collectAsStateWithLifecycle()
    var pending by remember { mutableStateOf<Pair<PeopleSide, PersonRecord>?>(null) }
    LaunchedEffect(Unit) { viewModel.refreshPeople() }

    Scaffold(
        topBar = {
            KcbTopBar {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                }
                Text("人员管理", fontWeight = FontWeight.SemiBold)
            }
        },
    ) { inner ->
        Column(
            Modifier
                .padding(inner)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
        ) {
            PeopleGroup(
                title = "课程表",
                people = kcbPeople,
                busy = busy,
                emptyText = if (busy) "正在读取…" else "还没有课程表人员",
                summary = { if (it.kcbTimetable) "课程表" else "无数据" },
                onDelete = { pending = PeopleSide.Kcb to it },
            )
            PeopleGroup(
                title = "MarkQ",
                people = markqPeople,
                busy = busy,
                emptyText = if (busy) "正在读取…" else "还没有 MarkQ 人员",
                summary = ::markqSummary,
                onDelete = { pending = PeopleSide.MarkQ to it },
            )
        }
    }
    pending?.let { (side, person) ->
        val markq = side == PeopleSide.MarkQ
        AlertDialog(
            onDismissRequest = { if (!busy) pending = null },
            title = { Text("删除「${person.nickname}」？") },
            text = {
                Text(
                    if (markq) "只删除 MarkQ 里由这个昵称创建的标记和模板。"
                    else "只删除课程表网盘里这个昵称的文件。",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (markq) viewModel.deleteMarkQPerson(person.nickname)
                        else viewModel.deleteKcbPerson(person.nickname)
                        pending = null
                    },
                    enabled = !busy,
                ) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }, enabled = !busy) { Text("取消") }
            },
        )
    }
}

@Composable
private fun PeopleGroup(
    title: String,
    people: List<PersonRecord>,
    busy: Boolean,
    emptyText: String,
    summary: (PersonRecord) -> String,
    onDelete: (PersonRecord) -> Unit,
) {
    Text(
        title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
    )
    if (people.isEmpty()) {
        Text(
            emptyText,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
        )
    }
    people.forEach { person ->
        ListItem(
            headlineContent = { Text(person.nickname) },
            supportingContent = { Text(summary(person)) },
            trailingContent = {
                TextButton(onClick = { onDelete(person) }, enabled = !busy) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private fun markqSummary(person: PersonRecord): String {
    val parts = buildList {
        if (person.sharedMarks > 0) add("共享标记 ${person.sharedMarks}")
        if (person.independentMarks > 0) add("独立标记 ${person.independentMarks}")
        if (person.templates > 0) add("模板 ${person.templates}")
    }
    return parts.joinToString(" · ").ifBlank { "无数据" }
}

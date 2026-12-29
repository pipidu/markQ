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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeopleScreen(viewModel: AppViewModel, onBack: () -> Unit) {
    val people by viewModel.people.collectAsStateWithLifecycle()
    val busy by viewModel.peopleBusy.collectAsStateWithLifecycle()
    var pending by remember { mutableStateOf<PersonRecord?>(null) }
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
            if (people.isEmpty()) {
                Text(
                    if (busy) "正在读取…" else "还没有人员",
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                )
            }
            people.forEach { person ->
                ListItem(
                    headlineContent = { Text(person.nickname) },
                    supportingContent = { Text(personSummary(person)) },
                    trailingContent = {
                        TextButton(
                            onClick = { pending = person },
                            enabled = !busy,
                        ) { Text("删除", color = MaterialTheme.colorScheme.error) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
    pending?.let { person ->
        AlertDialog(
            onDismissRequest = { if (!busy) pending = null },
            title = { Text("删除「${person.nickname}」的数据？") },
            text = { Text("会删除这个昵称的课程表文件，以及 MarkQ 里由他创建的标记和模板。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deletePerson(person.nickname)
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

private fun personSummary(person: PersonRecord): String {
    val parts = buildList {
        if (person.kcbTimetable) add("课程表")
        if (person.sharedMarks > 0) add("共享标记 ${person.sharedMarks}")
        if (person.independentMarks > 0) add("独立标记 ${person.independentMarks}")
        if (person.templates > 0) add("模板 ${person.templates}")
    }
    return parts.joinToString(" · ").ifBlank { "无数据" }
}

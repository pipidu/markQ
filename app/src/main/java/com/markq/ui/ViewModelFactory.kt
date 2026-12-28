package com.markq.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.markq.MarkQRuntime

@Composable
inline fun <reified VM : ViewModel> appViewModel(): VM {
    val runtime = MarkQRuntime
    return viewModel(
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val repo = runtime.container.repository
                val updates = runtime.container.updateManager
                val created: ViewModel = when (modelClass) {
                    com.markq.ui.home.HomeViewModel::class.java -> com.markq.ui.home.HomeViewModel(repo)
                    com.markq.ui.setup.SetupViewModel::class.java -> com.markq.ui.setup.SetupViewModel(repo, runtime.app)
                    com.markq.ui.settings.SettingsViewModel::class.java ->
                        com.markq.ui.settings.SettingsViewModel(repo, updates, runtime.app)
                    com.markq.ui.editor.EditorViewModel::class.java ->
                        com.markq.ui.editor.EditorViewModel(repo, runtime.container.places)
                    com.markq.ui.templates.TemplateListViewModel::class.java ->
                        com.markq.ui.templates.TemplateListViewModel(repo)
                    com.markq.ui.templates.TemplateEditorViewModel::class.java ->
                        com.markq.ui.templates.TemplateEditorViewModel(repo)
                    com.markq.ui.MainViewModel::class.java -> com.markq.ui.MainViewModel(repo, updates, runtime.app)
                    else -> error("Unknown ViewModel ${modelClass.simpleName}")
                }
                return created as T
            }
        },
    )
}

package com.bintianqi.owndroid.feature.work_profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bintianqi.owndroid.R
import com.bintianqi.owndroid.ui.CancelTextButton
import com.bintianqi.owndroid.ui.ConfirmTextButton
import com.bintianqi.owndroid.ui.FullWidthCheckBoxItem
import com.bintianqi.owndroid.ui.MyLazyScaffold
import com.bintianqi.owndroid.ui.NavIcon
import com.bintianqi.owndroid.ui.NoneText
import com.bintianqi.owndroid.ui.TopBarSearchTextField
import com.bintianqi.owndroid.ui.navigation.Destination
import com.bintianqi.owndroid.utils.BottomPadding
import com.bintianqi.owndroid.utils.HorizontalPadding
import com.bintianqi.owndroid.utils.adaptiveInsets
import com.bintianqi.owndroid.utils.formatDate
import com.bintianqi.owndroid.utils.searchInString

@Composable
fun CrossProfileIntentFilterScreen(
    vm: CrossProfileIntentFilterViewModel, onNavigateUp: () -> Unit, navigate: (Destination) -> Unit
) {
    val filterList by vm.filterListState.collectAsState()
    val filtersChanged by vm.filtersChangedState.collectAsState()
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        if (it != null) vm.importFilters(it)
    }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) {
        if (it != null) vm.exportFilters(it)
    }
    val selectedItems = remember { mutableStateListOf<Long>() }
    var confirmDeleteDialog by remember { mutableStateOf(false) }
    val hf = LocalHapticFeedback.current
    MyLazyScaffold(R.string.intent_filter, onNavigateUp, {
        if (selectedItems.isEmpty()) {
            IconButton({
                navigate(Destination.AddCrossProfileIntentFilter(-1))
            }) {
                Icon(Icons.Default.Add, null)
            }
            IconButton({
                navigate(Destination.CrossProfileIntentFilterPresets)
            }) {
                Icon(Icons.AutoMirrored.Default.List, null)
            }
            if (filtersChanged) FilledIconButton(vm::applyFilters) {
                Icon(Icons.Default.Check, null)
            }
        } else {
            IconButton({
                selectedItems.forEach {
                    vm.deleteEntry(it)
                }
                selectedItems.clear()
            }) {
                Icon(Icons.Outlined.Delete, null)
            }
        }
        var menu by remember { mutableStateOf(false) }
        Box {
            if (selectedItems.isEmpty()) IconButton({ menu = !menu }) {
                Icon(Icons.Default.MoreVert, null)
            }
            DropdownMenu(menu, { menu = false }) {
                DropdownMenuItem(
                    { Text(stringResource(R.string.import_str)) },
                    {
                        importLauncher.launch(arrayOf("application/json"))
                        menu = false
                    },
                    leadingIcon = {
                        Icon(painterResource(R.drawable.file_open_fill0), null)
                    }
                )
                if (filterList.isNotEmpty()) DropdownMenuItem(
                    { Text(stringResource(R.string.export)) },
                    {
                        exportLauncher.launch("owndroid_intent_filters_v2")
                        menu = false
                    },
                    leadingIcon = {
                        Icon(painterResource(R.drawable.file_export_fill0), null)
                    }
                )
                HorizontalDivider()
                DropdownMenuItem(
                    { Text(stringResource(R.string.delete)) },
                    {
                        confirmDeleteDialog = true
                        menu = false
                    },
                    leadingIcon = { Icon(Icons.Outlined.Delete, null) }
                )
            }
        }
    }) {
        if (filterList.isEmpty()) item {
            NoneText()
        }
        items(filterList, { it.id }) {
            val mod = Modifier
                .background(
                    if (it.id in selectedItems) MaterialTheme.colorScheme.primaryContainer
                    else Color.Transparent
                )
                .combinedClickable(onLongClick = {
                    if (it.id !in selectedItems) selectedItems += it.id
                    hf.performHapticFeedback(HapticFeedbackType.LongPress)
                }) {
                    if (selectedItems.isEmpty()) {
                        navigate(Destination.AddCrossProfileIntentFilter(it.id))
                    } else {
                        if (it.id in selectedItems) {
                            selectedItems -= it.id
                        } else {
                            selectedItems += it.id
                        }
                    }
                }
                .padding(16.dp, 4.dp, 8.dp, 4.dp)
            Column(Modifier.animateItem()) {
                Row(
                    mod,
                    Arrangement.SpaceBetween, Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1F)) {
                        @Composable
                        fun SummaryText(list: List<String>) {
                            if (list.isNotEmpty()) Text(
                                list.joinToString(),
                                Modifier.alpha(0.7F),
                                style = MaterialTheme.typography.bodyMedium,
                                overflow = TextOverflow.Ellipsis,
                                maxLines = 1
                            )
                        }
                        SummaryText(it.options.actions)
                        SummaryText(it.options.categories)
                        SummaryText(it.options.mimeTypes)
                        Text(
                            stringResource(directionTextMap[it.direction]!!),
                            Modifier.alpha(0.7F), style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            formatDate(it.time),
                            Modifier.alpha(0.6F), style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Switch(it.enabled, { enabled ->
                        vm.setEnabled(it.id, enabled)
                    }, Modifier.padding(start = 6.dp))
                }
                HorizontalDivider()
            }
        }
        item {
            Spacer(Modifier.height(BottomPadding))
        }
    }
    if (confirmDeleteDialog) AlertDialog(
        text = { Text(stringResource(R.string.delete_all_filters_confirmation)) },
        onDismissRequest = { confirmDeleteDialog = false },
        confirmButton = {
            ConfirmTextButton {
                confirmDeleteDialog = false
                vm.deleteAllFilters()
            }
        },
        dismissButton = {
            CancelTextButton { confirmDeleteDialog = false }
        }
    )
}

private enum class IFDialog(val title: String) {
    None(""), Action("Action"), Category("Category"), MimeType("MIME type"), DeleteConfirmation("")
}

private fun LazyListScope.filterEditorSection(
    title: String, list: SnapshotStateList<String>, onAdd: (Int) -> Unit
) {
    item {
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = HorizontalPadding),
            Arrangement.SpaceBetween, Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            TextButton({ onAdd(-1) }) {
                Icon(Icons.Default.Add, null)
                Text(stringResource(R.string.add))
            }
        }
    }
    itemsIndexed(list) { index, text ->
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { onAdd(index) }
                .padding(horizontal = HorizontalPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text, Modifier.weight(1F))
            IconButton({ list.removeAt(index) }) {
                Icon(Icons.Default.Clear, stringResource(R.string.remove))
            }
        }
    }
}

@Composable
fun AddCrossProfileIntentFilterScreen(
    params: Destination.AddCrossProfileIntentFilter,
    vm: CrossProfileIntentFilterViewModel, navigateUp: () -> Unit
) {
    val editingMode = params.editingId != -1L
    val actions = rememberSaveable { mutableStateListOf<String>() }
    val categories = rememberSaveable { mutableStateListOf<String>() }
    val mimeTypes = rememberSaveable { mutableStateListOf<String>() }
    var emptyMime by rememberSaveable { mutableStateOf(false) }
    var dropdown by remember { mutableStateOf(false) }
    var direction by rememberSaveable { mutableIntStateOf(3) }
    var dialog by rememberSaveable { mutableStateOf(IFDialog.None) }
    var editingItemIndex by remember { mutableIntStateOf(-1) }
    var initialized by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!initialized && editingMode) {
            val entry = vm.filterListState.value.find { it.id == params.editingId }!!
            actions.addAll(entry.options.actions)
            categories.addAll(entry.options.categories)
            mimeTypes.addAll(entry.options.mimeTypes)
            emptyMime = entry.emptyMime
            direction = entry.direction
        }
        initialized = true
    }
    MyLazyScaffold(
        if (editingMode) R.string.edit else R.string.add_filter,
        navigateUp,
        {
            if (editingMode) IconButton({
                dialog = IFDialog.DeleteConfirmation
            }) {
                Icon(Icons.Outlined.Delete, stringResource(R.string.delete))
            }
            FilledIconButton({
                val options = IntentFilterOptions(actions, categories, mimeTypes)
                if (params.editingId == -1L) {
                    vm.addFilter(options, emptyMime, direction)
                } else {
                    vm.updateFilter(params.editingId, options, emptyMime, direction)
                }
                navigateUp()
            }) {
                Icon(Icons.Default.Check, stringResource(R.string.apply))
            }
        }
    ) {
        item {
            ExposedDropdownMenuBox(
                dropdown, { dropdown = it },
                Modifier.padding(HorizontalPadding, 5.dp)
            ) {
                OutlinedTextField(
                    stringResource(directionTextMap[direction]!!), {},
                    Modifier
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth(),
                    label = { Text(stringResource(R.string.direction)) }, readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(dropdown) }
                )
                ExposedDropdownMenu(dropdown, { dropdown = false }) {
                    directionTextMap.forEach {
                        DropdownMenuItem({ Text(stringResource(it.value)) }, {
                            direction = it.key
                            dropdown = false
                        })
                    }
                }
            }
        }
        filterEditorSection("Actions", actions) {
            editingItemIndex = it
            dialog = IFDialog.Action
        }
        filterEditorSection("Categories", categories) {
            editingItemIndex = it
            dialog = IFDialog.Category
        }
        filterEditorSection("MIME types", mimeTypes) {
            editingItemIndex = it
            dialog = IFDialog.MimeType
        }
        item {
            if (mimeTypes.isNotEmpty()) {
                FullWidthCheckBoxItem(R.string.allow_empty_mime, emptyMime) { emptyMime = it }
            }
            Spacer(Modifier.height(BottomPadding))
        }
    }
    if (dialog != IFDialog.None && dialog != IFDialog.DeleteConfirmation) {
        var input by rememberSaveable {
            mutableStateOf(
                when (dialog) {
                    IFDialog.Action -> actions.getOrElse(editingItemIndex) { "" }
                    IFDialog.Category -> categories.getOrElse(editingItemIndex) { "" }
                    IFDialog.MimeType -> categories.getOrElse(editingItemIndex) { "" }
                    else -> ""
                }
            )
        }
        AlertDialog(
            text = {
                OutlinedTextField(
                    input, { input = it },
                    Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.bodyLarge,
                    label = { Text(dialog.title) },
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Done, keyboardType = KeyboardType.Ascii
                    )
                )
            },
            dismissButton = {
                CancelTextButton { dialog = IFDialog.None }
            },
            confirmButton = {
                ConfirmTextButton(input.isNotBlank()) {
                    if (editingItemIndex != -1) {
                        when (dialog) {
                            IFDialog.Action -> actions[editingItemIndex] = input
                            IFDialog.Category -> categories[editingItemIndex] = input
                            IFDialog.MimeType -> mimeTypes[editingItemIndex] = input
                            else -> {}
                        }
                    } else {
                        when (dialog) {
                            IFDialog.Action -> actions += input
                            IFDialog.Category -> categories += input
                            IFDialog.MimeType -> mimeTypes += input
                            else -> {}
                        }
                    }
                    dialog = IFDialog.None
                }
            },
            onDismissRequest = { dialog = IFDialog.None }
        )
    }
    if (dialog == IFDialog.DeleteConfirmation) AlertDialog(
        title = { Text(stringResource(R.string.delete)) },
        text = { Text(stringResource(R.string.are_you_sure)) },
        dismissButton = {
            CancelTextButton { dialog = IFDialog.None }
        },
        confirmButton = {
            ConfirmTextButton {
                vm.deleteEntry(params.editingId)
                dialog = IFDialog.None
                navigateUp()
            }
        },
        onDismissRequest = { dialog = IFDialog.None }
    )
}

@Composable
fun CrossProfileIntentFilterPresetsScreen(
    vm: CrossProfileIntentFilterViewModel, navigateUp: () -> Unit
) {
    var dialog by remember { mutableStateOf<IntentFilterPreset?>(null) }
    var searchMode by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val displayedPresets = if (!searchMode || query.isBlank()) {
        crossProfileIntentFilterPresets
    } else {
        crossProfileIntentFilterPresets.filter {
            searchInString(query, stringResource(it.name)) ||
                    searchInString(query, it.action)
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                {
                    if (searchMode) {
                        TopBarSearchTextField(query, { query = it }) { searchMode = false }
                    } else {
                        Text(stringResource(R.string.presets))
                    }
                },
                navigationIcon = { NavIcon(navigateUp) },
                actions = {
                    if (!searchMode) IconButton({ searchMode = true }) {
                        Icon(Icons.Default.Search, stringResource(R.string.search))
                    }
                }
            )
        },
        contentWindowInsets = adaptiveInsets()
    ) { paddingValues ->
        LazyColumn(Modifier.padding(paddingValues)) {
            item {
                if (displayedPresets.isEmpty()) NoneText()
            }
            items(displayedPresets, { it.name }) {
                Row(
                    Modifier
                        .padding(HorizontalPadding, 3.dp, 8.dp, 3.dp)
                        .animateItem(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(Modifier.weight(1F), verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(it.icon), null)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(stringResource(it.name))
                            Text(
                                it.action,
                                Modifier.alpha(0.7F),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    IconButton({ dialog = it }) {
                        Icon(Icons.Default.Add, null)
                    }
                }
            }
            item {
                Spacer(Modifier.height(BottomPadding))
            }
        }
    }
    if (dialog != null) {
        var direction by remember { mutableIntStateOf(3) }
        AlertDialog(
            title = {
                Text(stringResource(dialog!!.name))
            },
            text = {
                Column {
                    var dropdown by remember { mutableStateOf(false) }
                    Text(dialog!!.action)
                    ExposedDropdownMenuBox(
                        dropdown, { dropdown = it }, Modifier.padding(top = 5.dp)
                    ) {
                        OutlinedTextField(
                            stringResource(directionTextMap[direction]!!), {},
                            Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth(),
                            textStyle = MaterialTheme.typography.bodyLarge,
                            label = { Text(stringResource(R.string.direction)) }, readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(dropdown) }
                        )
                        ExposedDropdownMenu(dropdown, { dropdown = false }) {
                            directionTextMap.forEach {
                                DropdownMenuItem({ Text(stringResource(it.value)) }, {
                                    direction = it.key
                                    dropdown = false
                                })
                            }
                        }
                    }
                }
            },
            confirmButton = {
                ConfirmTextButton {
                    vm.addPreset(dialog!!, direction)
                    dialog = null
                }
            },
            dismissButton = {
                CancelTextButton { dialog = null }
            },
            onDismissRequest = { dialog = null }
        )
    }
}

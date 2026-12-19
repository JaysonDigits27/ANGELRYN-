package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GroupWork
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.CollabProject
import com.example.data.DEFAULT_COLLECTION_TEMPLATES
import com.example.data.PersonalCollection
import com.example.data.Post
import com.example.data.UserProfile
import com.example.data.decodeContribution
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LavenderContainer
import com.example.ui.theme.PureWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollabStudioScreen(
    projects: List<CollabProject>,
    writers: List<UserProfile>,
    currentUserId: String,
    onCreateProject: (title: String, desc: String, openingLines: String, invited: List<UserProfile>) -> Unit,
    onAddContribution: (CollabProject, String) -> Unit,
    onPublishProject: (CollabProject) -> Unit,
    onDeleteProject: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var showCreate by remember { mutableStateOf(false) }
    var selectedProject by remember { mutableStateOf<CollabProject?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Collaboration Studio", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("collab_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreate = true },
                containerColor = LavenderAccent,
                contentColor = PureWhite,
                modifier = Modifier.testTag("create_collab_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Start collaborative poem")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (projects.isEmpty()) {
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.GroupWork, null, tint = LavenderAccent, modifier = Modifier.size(36.dp))
                            Text("Co-write a poem together", fontWeight = FontWeight.SemiBold)
                            Text("Invite fellow poets to contribute stanzas with protected drafts and automatic contributor credits.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            items(projects, key = { it.id }) { proj ->
                val isMember = proj.ownerId == currentUserId || currentUserId in proj.collaboratorIds
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { selectedProject = proj },
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (proj.status == "PUBLISHED") EmeraldSuccess.copy(alpha = 0.15f) else LavenderContainer
                            ) {
                                Text(
                                    text = if (proj.status == "PUBLISHED") "Published" else "Draft • Protected",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (proj.status == "PUBLISHED") EmeraldSuccess else DeepNavy,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (proj.ownerId == currentUserId) {
                                IconButton(onClick = { onDeleteProject(proj.id) }) {
                                    Icon(Icons.Default.Delete, "Delete project", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                        Text(proj.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Writers: ${proj.collaboratorNames.values.distinct().joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (proj.draftBody.isNotBlank()) {
                            Text(
                                text = proj.draftBody,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                fontFamily = FontFamily.Serif,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${proj.contributions.size} stanza(s)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (isMember && proj.status == "DRAFT") {
                                OutlinedButton(onClick = { selectedProject = proj }) {
                                    Icon(Icons.Default.Edit, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Open Studio")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedProject?.let { latest ->
        val fresh = projects.firstOrNull { it.id == latest.id } ?: latest
        val isMember = fresh.ownerId == currentUserId || currentUserId in fresh.collaboratorIds
        var newStanza by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { selectedProject = null }) {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(fresh.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        IconButton(onClick = { selectedProject = null }) { Icon(Icons.Default.Close, "Close") }
                    }
                    Text("Credits: ${fresh.collaboratorNames.values.distinct().joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = LavenderAccent)
                    HorizontalDivider()
                    fresh.contributions.forEach { raw ->
                        val entry = decodeContribution(raw)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(entry.authorName, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = LavenderAccent)
                                Text(entry.text, fontFamily = FontFamily.Serif, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    if (isMember && fresh.status == "DRAFT") {
                        OutlinedTextField(
                            value = newStanza,
                            onValueChange = { newStanza = it.take(1200) },
                            label = { Text("Add your stanza or line") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                if (newStanza.isNotBlank()) {
                                    onAddContribution(fresh, newStanza)
                                    newStanza = ""
                                }
                            },
                            enabled = newStanza.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = LavenderAccent, contentColor = PureWhite)
                        ) {
                            Text("Contribute Stanza")
                        }
                        if (fresh.ownerId == currentUserId && fresh.draftBody.isNotBlank()) {
                            Button(
                                onClick = {
                                    onPublishProject(fresh)
                                    selectedProject = null
                                },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = DeepNavy, contentColor = PureWhite)
                            ) {
                                Icon(Icons.Default.Publish, null)
                                Spacer(Modifier.width(6.dp))
                                Text("Publish with Contributor Credits")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var opening by remember { mutableStateOf("") }
        val selectedIds = remember { mutableStateListOf<String>() }
        val availableWriters = remember(writers, currentUserId) { writers.filter { it.userId != currentUserId } }
        Dialog(onDismissRequest = { showCreate = false }) {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("New Collaborative Poem", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { showCreate = false }) { Icon(Icons.Default.Close, "Close") }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it.take(120) }, label = { Text("Working title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it.take(300) }, label = { Text("Theme or note for collaborators") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = opening, onValueChange = { opening = it.take(1200) }, label = { Text("Opening lines (optional)") }, minLines = 2, maxLines = 4, modifier = Modifier.fillMaxWidth())
                    Text("Invite collaborators (required to edit draft):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Column(Modifier.heightIn(max = 180.dp).verticalScroll(rememberScrollState())) {
                        availableWriters.take(25).forEach { w ->
                            val checked = w.userId in selectedIds
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    if (checked) selectedIds.remove(w.userId) else selectedIds.add(w.userId)
                                }.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = checked, onCheckedChange = {
                                    if (it && w.userId !in selectedIds) selectedIds.add(w.userId) else selectedIds.remove(w.userId)
                                })
                                Text("${w.displayName} (@${w.username})", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    Button(
                        onClick = {
                            val invited = availableWriters.filter { it.userId in selectedIds }
                            onCreateProject(title, desc, opening, invited)
                            showCreate = false
                        },
                        enabled = title.trim().length >= 2,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepNavy, contentColor = PureWhite)
                    ) {
                        Text("Create Protected Draft")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionsScreen(
    collections: List<PersonalCollection>,
    allPosts: List<Post>,
    currentUserId: String,
    onSaveCollection: (PersonalCollection) -> Unit,
    onTogglePostInCollection: (PersonalCollection, String) -> Unit,
    onDeleteCollection: (String) -> Unit,
    onOpenPost: (Post) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var showCreate by remember { mutableStateOf(false) }
    var openCol by remember { mutableStateOf<PersonalCollection?>(null) }
    val postsById = remember(allPosts) { allPosts.associateBy { it.id } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Personal Collections", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("collections_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreate = true },
                containerColor = DeepNavy,
                contentColor = PureWhite,
                modifier = Modifier.testTag("create_collection_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "New collection")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Quick Create Folders:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DEFAULT_COLLECTION_TEMPLATES.forEach { tmpl ->
                        FilterChip(
                            selected = collections.any { it.ownerId == currentUserId && it.name.equals(tmpl, true) },
                            onClick = {
                                if (collections.none { it.ownerId == currentUserId && it.name.equals(tmpl, true) }) {
                                    onSaveCollection(PersonalCollection(name = tmpl, isPublic = false))
                                }
                            },
                            label = { Text(tmpl) }
                        )
                    }
                }
            }
            if (collections.isEmpty()) {
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Folder, null, tint = LavenderAccent, modifier = Modifier.size(36.dp))
                            Text("Organize your favorite words", fontWeight = FontWeight.SemiBold)
                            Text("Tap a quick folder above or + to create a private or public collection.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            items(collections, key = { it.id }) { col ->
                val isMine = col.ownerId == currentUserId
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { openCol = col },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Bookmark, null, tint = LavenderAccent, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(col.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(
                                        imageVector = if (col.isPublic) Icons.Default.Public else Icons.Default.Lock,
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${if (col.isPublic) "Public" else "Private"} • ${col.postIds.size} saved",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        if (isMine) {
                            IconButton(onClick = { onDeleteCollection(col.id) }) {
                                Icon(Icons.Default.Delete, "Delete collection", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    openCol?.let { raw ->
        val fresh = collections.firstOrNull { it.id == raw.id } ?: raw
        val isMine = fresh.ownerId == currentUserId
        Dialog(onDismissRequest = { openCol = null }) {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(fresh.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        IconButton(onClick = { openCol = null }) { Icon(Icons.Default.Close, "Close") }
                    }
                    if (isMine) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Make Collection Public", style = MaterialTheme.typography.bodySmall)
                            Switch(
                                checked = fresh.isPublic,
                                onCheckedChange = { onSaveCollection(fresh.copy(isPublic = it)) }
                            )
                        }
                    }
                    HorizontalDivider()
                    LazyColumn(Modifier.heightIn(max = 300.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val saved = fresh.postIds.mapNotNull { postsById[it] }
                        if (saved.isEmpty()) {
                            item { Text("No posts saved here yet. Tap Save on any poem or post.", style = MaterialTheme.typography.bodySmall) }
                        }
                        items(saved, key = { it.id }) { p ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    openCol = null
                                    onOpenPost(p)
                                }.padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(p.title.ifBlank { p.postType }, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("by ${p.authorName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (isMine) {
                                    IconButton(onClick = { onTogglePostInCollection(fresh, p.id) }) {
                                        Icon(Icons.Default.Close, "Remove from folder")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var isPublic by remember { mutableStateOf(false) }
        Dialog(onDismissRequest = { showCreate = false }) {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Create Collection", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { showCreate = false }) { Icon(Icons.Default.Close, "Close") }
                    }
                    OutlinedTextField(value = name, onValueChange = { name = it.take(60) }, label = { Text("Folder name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it.take(200) }, label = { Text("Description (optional)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Public on my profile", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = isPublic, onCheckedChange = { isPublic = it })
                    }
                    Button(
                        onClick = {
                            onSaveCollection(PersonalCollection(name = name, description = desc, isPublic = isPublic))
                            showCreate = false
                        },
                        enabled = name.trim().length >= 2,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepNavy, contentColor = PureWhite)
                    ) {
                        Text("Save Folder")
                    }
                }
            }
        }
    }
}

@Composable
fun SaveToCollectionDialog(
    post: Post,
    collections: List<PersonalCollection>,
    currentUserId: String,
    onTogglePost: (PersonalCollection, String) -> Unit,
    onCreateCollection: (PersonalCollection) -> Unit,
    onDismiss: () -> Unit
) {
    val myCollections = remember(collections, currentUserId) {
        collections.filter { it.ownerId == currentUserId }
    }
    var newFolderName by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Save to Collection", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, "Close") }
                }
                LazyColumn(Modifier.heightIn(max = 220.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (myCollections.isEmpty()) {
                        item { Text("Create your first folder below!", style = MaterialTheme.typography.bodySmall) }
                    }
                    items(myCollections, key = { it.id }) { col ->
                        val saved = post.id in col.postIds
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { onTogglePost(col, post.id) }.padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = saved, onCheckedChange = { onTogglePost(col, post.id) })
                            Text(col.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Text("${col.postIds.size}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newFolderName,
                        onValueChange = { newFolderName = it.take(60) },
                        label = { Text("New folder name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (newFolderName.trim().length >= 2) {
                                onCreateCollection(
                                    PersonalCollection(
                                        name = newFolderName.trim(),
                                        postIds = listOf(post.id)
                                    )
                                )
                                newFolderName = ""
                            }
                        },
                        enabled = newFolderName.trim().length >= 2
                    ) {
                        Text("Create")
                    }
                }
            }
        }
    }
}

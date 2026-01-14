package com.ezcaring.px.ui.screens.subject

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezcaring.px.data.model.*
import com.ezcaring.px.ui.components.*
import com.ezcaring.px.ui.theme.*

enum class DataTab(val title: String) {
    SUBJECTS("受測者"),
    ASSISTANTS("測試人員")
}

data class DataManagementState(
    val selectedTab: DataTab = DataTab.SUBJECTS,
    val searchText: String = "",
    val subjects: List<TestTakerResource> = emptyList(),
    val assistants: List<TestAssistantResource> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataManagementScreen(
    state: DataManagementState,
    onTabSelect: (DataTab) -> Unit,
    onSearchTextChange: (String) -> Unit,
    onSearchClick: () -> Unit,
    onAddClick: () -> Unit,
    onSubjectClick: (TestTakerResource) -> Unit,
    onAssistantDelete: (TestAssistantResource) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            PrimaryToolbar(title = "資料登錄")
        },
        containerColor = Color.White
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // 背景
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(Primary100, Color.White)
                            )
                        )
                )
                
                Column {
                    // Tab Selector
                    TabSelector(
                        selectedTab = state.selectedTab,
                        onTabSelect = onTabSelect
                    )
                    
                    // Search Card
                    SearchCard(
                        searchText = state.searchText,
                        onSearchTextChange = onSearchTextChange,
                        onSearchClick = onSearchClick,
                        onAddClick = onAddClick,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                    )
                }
            }
            
            // List Header
            ListHeader(isSubjects = state.selectedTab == DataTab.SUBJECTS)
            
            // List Content
            LazyColumn(
                modifier = Modifier.fillMaxSize()
            ) {
                if (state.selectedTab == DataTab.SUBJECTS) {
                    if (state.subjects.isEmpty() && !state.isLoading) {
                        item {
                            EmptyStateView(
                                icon = Icons.Default.Person,
                                title = "尚無資料",
                                modifier = Modifier.padding(vertical = 80.dp)
                            )
                        }
                    } else {
                        items(state.subjects) { subject ->
                            SubjectRow(
                                subject = subject,
                                onClick = { onSubjectClick(subject) }
                            )
                        }
                    }
                } else {
                    if (state.assistants.isEmpty() && !state.isLoading) {
                        item {
                            EmptyStateView(
                                icon = Icons.Default.Person,
                                title = "尚無資料",
                                modifier = Modifier.padding(vertical = 80.dp)
                            )
                        }
                    } else {
                        items(state.assistants) { assistant ->
                            AssistantRow(
                                assistant = assistant,
                                onDelete = { onAssistantDelete(assistant) }
                            )
                        }
                    }
                }
                
                if (state.isLoading) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(all = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = Primary600)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabSelector(
    selectedTab: DataTab,
    onTabSelect: (DataTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 20.dp)
    ) {
        DataTab.entries.forEachIndexed { index, tab ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onTabSelect(tab) }
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = tab.title,
                    fontSize = 14.sp,
                    color = if (selectedTab == tab) Primary600 else Grey500
                )
                if (selectedTab == tab) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(Primary600)
                    )
                }
            }
            if (index < DataTab.entries.size - 1) {
                Spacer(modifier = Modifier.width(12.dp))
            }
        }
    }
}

@Composable
private fun SearchCard(
    searchText: String,
    onSearchTextChange: (String) -> Unit,
    onSearchClick: () -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(size = 16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(all = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "列表",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Grey900
                )
                TextButton(onClick = onAddClick) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = Primary600
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "新增", color = Primary600)
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            PrimaryTextField(
                value = searchText,
                onValueChange = onSearchTextChange,
                placeholder = "搜尋姓名",
                leadingIcon = Icons.Default.Search,
                maxLength = 15
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            PrimaryButton(
                text = "搜尋",
                onClick = onSearchClick
            )
        }
    }
}

@Composable
private fun ListHeader(isSubjects: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Primary600)
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        if (isSubjects) {
            Text("受測者", color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Text("性別", color = Color.White, fontSize = 12.sp, modifier = Modifier.width(40.dp))
            Text("生日", color = Color.White, fontSize = 12.sp, modifier = Modifier.width(80.dp))
            Text("年齡", color = Color.White, fontSize = 12.sp, modifier = Modifier.width(40.dp))
            Text("測試人員", color = Color.White, fontSize = 12.sp, modifier = Modifier.width(100.dp))
        } else {
            Text("測試人員", color = Color.White, fontSize = 12.sp, modifier = Modifier.width(80.dp))
            Text("員工編號", color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Text("操作", color = Color.White, fontSize = 12.sp, modifier = Modifier.width(60.dp))
        }
    }
}

@Composable
private fun SubjectRow(
    subject: TestTakerResource,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .background(Color.White),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = subject.name,
            color = Primary600,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = Gender.fromValue(subject.genderType)?.displayName ?: "",
            color = Grey900,
            fontSize = 12.sp,
            modifier = Modifier.width(40.dp)
        )
        Text(
            text = subject.birthDate,
            color = Grey900,
            fontSize = 12.sp,
            modifier = Modifier.width(80.dp)
        )
        Text(
            text = "${subject.age}",
            color = Grey900,
            fontSize = 12.sp,
            modifier = Modifier.width(40.dp)
        )
        Row(
            modifier = Modifier.width(100.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = subject.testAssistants.firstOrNull()?.name ?: "-",
                color = if (subject.testAssistants.isEmpty()) Grey900 else Primary600,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = Grey400,
                modifier = Modifier.size(16.dp)
            )
        }
    }
    HorizontalDivider(color = Grey100)
}

@Composable
private fun AssistantRow(
    assistant: TestAssistantResource,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .background(Color.White),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = assistant.name,
            color = Primary600,
            fontSize = 12.sp,
            modifier = Modifier.width(80.dp)
        )
        Text(
            text = assistant.employeeIdNumber,
            color = Grey900,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f)
        )
        IconButton(
            onClick = onDelete,
            enabled = !assistant.isAssistingTesting,
            modifier = Modifier.width(60.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "刪除",
                tint = if (assistant.isAssistingTesting) Grey200 else Error500
            )
        }
    }
    HorizontalDivider(color = Grey100)
}

// ============== 新增受測者頁面 ==============

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSubjectScreen(
    name: String,
    gender: Gender?,
    birthDate: String,
    onNameChange: (String) -> Unit,
    onGenderChange: (Gender) -> Unit,
    onBirthDateChange: (String) -> Unit,
    onSaveClick: () -> Unit,
    onBackClick: () -> Unit,
    isLoading: Boolean = false,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            PrimaryToolbar(
                title = "新增受測者",
                onBackClick = onBackClick
            )
        },
        containerColor = Grey50
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(all = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            PrimaryCard {
                Column {
                    PrimaryTextField(
                        value = name,
                        onValueChange = onNameChange,
                        label = "姓名",
                        placeholder = "請輸入姓名"
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Text(
                        text = "性別",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Grey900
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row {
                        Gender.entries.forEach { g ->
                            Row(
                                modifier = Modifier
                                    .clickable { onGenderChange(g) }
                                    .padding(end = 24.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = gender == g,
                                    onClick = { onGenderChange(g) },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = Primary600
                                    )
                                )
                                Text(text = g.displayName, fontSize = 14.sp, color = Grey900)
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    PrimaryTextField(
                        value = birthDate,
                        onValueChange = onBirthDateChange,
                        label = "出生日期",
                        placeholder = "YYYY/MM/DD"
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            PrimaryButton(
                text = "儲存",
                onClick = onSaveClick,
                isLoading = isLoading,
                enabled = name.isNotEmpty() && gender != null && birthDate.isNotEmpty()
            )
        }
    }
}

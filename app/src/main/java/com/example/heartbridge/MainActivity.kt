package com.example.heartbridge

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter

enum class UserRole { TEACHER, PARENT }

enum class MoodType(val label: String, val emoji: String, val badgeColor: Color) {
    CALM("平靜", "🙂", Color(0xFFE0F2FE)),
    HAPPY("開心", "😄", Color(0xFFFEF3C7)),
    ANXIOUS("焦慮", "😟", Color(0xFFEDE9FE)),
    RESISTANT("抗拒", "😣", Color(0xFFFFE4E6))
}

data class StudentProfile(
    val studentId: String, // 同時作為家長登入序號
    val name: String,
    val avatarColor: Color
)

data class ObservationRecord(
    val id: String,
    val studentId: String,
    val date: LocalDate,
    val timeText: String,
    val hasStimulus: Boolean, // 是否受到刺激
    val stimulusSource: String, // 刺激來源 / 情境
    val mood: MoodType,
    val note: String,
    val authorRole: UserRole // TEACHER 或 PARENT
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Color(0xFF2E7D6B),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFD9F0EA),
                    onPrimaryContainer = Color(0xFF0E3B31),
                    background = Color(0xFFF8F7F4),
                    surface = Color.White,
                    onSurface = Color(0xFF1F2937),
                    error = Color(0xFFDC2626)
                )
            ) {
                HeartBridgeApp()
            }
        }
    }
}

@Composable
fun HeartBridgeApp() {
    val today = remember { LocalDate.now() }

    val students = remember {
        mutableStateListOf(
            StudentProfile("S2026001", "林小晴", Color(0xFFF59E0B)),
            StudentProfile("S2026002", "陳子豪", Color(0xFF0EA5E9))
        )
    }

    val records = remember {
        mutableStateListOf(
            ObservationRecord(
                id = "r1",
                studentId = "S2026001",
                date = today,
                timeText = "10:15",
                hasStimulus = true,
                stimulusSource = "播放輕音樂",
                mood = MoodType.HAPPY,
                note = "聽到音樂時轉頭並露出笑容",
                authorRole = UserRole.TEACHER
            ),
            ObservationRecord(
                id = "r2",
                studentId = "S2026001",
                date = today.minusDays(2),
                timeText = "19:30",
                hasStimulus = true,
                stimulusSource = "睡前鋼琴聲",
                mood = MoodType.CALM,
                note = "在家聽音樂情緒穩定",
                authorRole = UserRole.PARENT
            ),
            ObservationRecord(
                id = "r3",
                studentId = "S2026002",
                date = today.minusDays(1),
                timeText = "14:10",
                hasStimulus = false,
                stimulusSource = "桌面積木操作",
                mood = MoodType.CALM,
                note = "維持平靜狀態",
                authorRole = UserRole.TEACHER
            )
        )
    }

    // 導航與登入狀態
    var loggedInRole by remember { mutableStateOf<UserRole?>(null) }
    var activeParentStudentId by remember { mutableStateOf<String?>(null) }
    var selectedTeacherStudentId by remember { mutableStateOf<String?>(null) }

    // 新增學生對話框狀態
    var showAddStudentDialog by remember { mutableStateOf(false) }

    // 新增 / 編輯紀錄對話框狀態
    var recordModalTargetStudentId by remember { mutableStateOf<String?>(null) }
    var recordModalDefaultDate by remember { mutableStateOf(today) }
    var editingRecord by remember { mutableStateOf<ObservationRecord?>(null) }

    fun logoutAll() {
        loggedInRole = null
        activeParentStudentId = null
        selectedTeacherStudentId = null
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        when {
            loggedInRole == null -> {
                LoginScreen(
                    students = students,
                    onTeacherLoginSuccess = {
                        loggedInRole = UserRole.TEACHER
                        selectedTeacherStudentId = null
                    },
                    onParentLoginSuccess = { matchedStudent ->
                        loggedInRole = UserRole.PARENT
                        activeParentStudentId = matchedStudent.studentId
                    }
                )
            }

            loggedInRole == UserRole.TEACHER -> {
                val selectedStudent = students.find { it.studentId == selectedTeacherStudentId }
                if (selectedStudent == null) {
                    TeacherClassGridScreen(
                        students = students,
                        records = records,
                        onOpenStudent = { student ->
                            selectedTeacherStudentId = student.studentId
                        },
                        onOpenAddStudent = { showAddStudentDialog = true },
                        onLogout = { logoutAll() }
                    )
                } else {
                    StudentDetailScreen(
                        student = selectedStudent,
                        viewerRole = UserRole.TEACHER,
                        records = records.filter { it.studentId == selectedStudent.studentId },
                        onBack = { selectedTeacherStudentId = null },
                        onAddRecordForDate = { targetDate ->
                            editingRecord = null
                            recordModalDefaultDate = targetDate
                            recordModalTargetStudentId = selectedStudent.studentId
                        },
                        onEditRecord = { rec ->
                            editingRecord = rec
                            recordModalDefaultDate = rec.date
                            recordModalTargetStudentId = selectedStudent.studentId
                        }
                    )
                }
            }

            loggedInRole == UserRole.PARENT -> {
                val myChild = students.find { it.studentId == activeParentStudentId }
                if (myChild == null) {
                    logoutAll()
                } else {
                    StudentDetailScreen(
                        student = myChild,
                        viewerRole = UserRole.PARENT,
                        records = records.filter { it.studentId == myChild.studentId },
                        onBack = { logoutAll() },
                        onAddRecordForDate = { targetDate ->
                            editingRecord = null
                            recordModalDefaultDate = targetDate
                            recordModalTargetStudentId = myChild.studentId
                        },
                        onEditRecord = { rec ->
                            editingRecord = rec
                            recordModalDefaultDate = rec.date
                            recordModalTargetStudentId = myChild.studentId
                        }
                    )
                }
            }
        }
    }

    // 教師新增學生並設定學號（即家長登入序號）
    if (showAddStudentDialog) {
        AddStudentDialog(
            existingIds = students.map { it.studentId }.toSet(),
            onDismiss = { showAddStudentDialog = false },
            onConfirm = { name, studentId, avatarColor ->
                students.add(
                    StudentProfile(
                        studentId = studentId.trim(),
                        name = name.trim(),
                        avatarColor = avatarColor
                    )
                )
                showAddStudentDialog = false
            }
        )
    }

    // 新增或編輯觀察紀錄彈窗
    val modalStudent = students.find { it.studentId == recordModalTargetStudentId }
    if (modalStudent != null && loggedInRole != null) {
        RecordEditorDialog(
            student = modalStudent,
            defaultDate = recordModalDefaultDate,
            authorRole = loggedInRole!!,
            existingRecord = editingRecord,
            onDismiss = {
                recordModalTargetStudentId = null
                editingRecord = null
            },
            onSave = { saved ->
                val idx = records.indexOfFirst { it.id == saved.id }
                if (idx >= 0) {
                    records[idx] = saved
                } else {
                    records.add(0, saved)
                }
                recordModalTargetStudentId = null
                editingRecord = null
            }
        )
    }
}

@Composable
fun LoginScreen(
    students: List<StudentProfile>,
    onTeacherLoginSuccess: () -> Unit,
    onParentLoginSuccess: (StudentProfile) -> Unit
) {
    var parentCode by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "HeartBridge 心橋",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "親師情緒與行為觀察紀錄平台",
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFF6B7280)
        )
        Spacer(modifier = Modifier.height(32.dp))

        // 教師登入按鈕
        Button(
            onClick = onTeacherLoginSuccess,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Rounded.School, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("教師端登入（班級總覽）", fontSize = 16.sp, fontWeight = FontWeight.Medium)
        }

        Spacer(modifier = Modifier.height(24.dp))
        HorizontalDivider(color = Color(0xFFE5E7EB))
        Spacer(modifier = Modifier.height(24.dp))

        // 家長登入區塊
        OutlinedTextField(
            value = parentCode,
            onValueChange = {
                parentCode = it
                errorMsg = null
            },
            label = { Text("家長端：請輸入學生學號（如 S2026001）") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            isError = errorMsg != null
        )
        if (errorMsg != null) {
            Text(
                text = errorMsg!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .align(Alignment.Start)
                    .padding(top = 4.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
            onClick = {
                val matched = students.find { it.studentId.equals(parentCode.trim(), ignoreCase = true) }
                if (matched != null) {
                    onParentLoginSuccess(matched)
                } else {
                    errorMsg = "找不到此學號，請確認後重試"
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
        ) {
            Icon(Icons.Rounded.FamilyRestroom, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("家長端登入", fontSize = 16.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherClassGridScreen(
    students: List<StudentProfile>,
    records: List<ObservationRecord>,
    onOpenStudent: (StudentProfile) -> Unit,
    onOpenAddStudent: () -> Unit,
    onLogout: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("班級學生列表", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onLogout) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "登出")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onOpenAddStudent,
                icon = { Icon(Icons.Rounded.PersonAdd, contentDescription = null) },
                text = { Text("新增學生") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White
            )
        }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            items(students, key = { it.studentId }) { student ->
                val studentRecords = records.filter { it.studentId == student.studentId }
                val latestRecord = studentRecords.maxByOrNull { it.date }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenStudent(student) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(student.avatarColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = student.name.take(1),
                                color = Color.White,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = student.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "學號：${student.studentId}",
                            fontSize = 12.sp,
                            color = Color(0xFF6B7280)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        if (latestRecord != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(latestRecord.mood.badgeColor)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${latestRecord.mood.emoji} ${latestRecord.mood.label} · ${studentRecords.size}筆",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        } else {
                            Text(
                                text = "尚無紀錄",
                                fontSize = 12.sp,
                                color = Color(0xFF9CA3AF)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentDetailScreen(
    student: StudentProfile,
    viewerRole: UserRole,
    records: List<ObservationRecord>,
    onBack: () -> Unit,
    onAddRecordForDate: (LocalDate) -> Unit,
    onEditRecord: (ObservationRecord) -> Unit
) {
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }

    val recordsOnSelectedDate = records.filter { it.date == selectedDate }
    val datesWithRecords = records.map { it.date }.toSet()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(student.name, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(
                            text = if (viewerRole == UserRole.TEACHER) "教師檢視 · ${student.studentId}" else "家長檢視 · ${student.studentId}",
                            fontSize = 12.sp,
                            color = Color(0xFF6B7280)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = if (viewerRole == UserRole.TEACHER) {
                                Icons.AutoMirrored.Rounded.ArrowBack
                            } else {
                                Icons.AutoMirrored.Rounded.Logout
                            },
                            contentDescription = "返回"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onAddRecordForDate(selectedDate) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "新增紀錄")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 88.dp)
        ) {
            item {
                MonthCalendarCard(
                    currentMonth = currentMonth,
                    selectedDate = selectedDate,
                    datesWithRecords = datesWithRecords,
                    onPreviousMonth = { currentMonth = currentMonth.minusMonths(1) },
                    onNextMonth = { currentMonth = currentMonth.plusMonths(1) },
                    onSelectDate = { selectedDate = it }
                )
            }

            item {
                Text(
                    text = "${selectedDate.format(DateTimeFormatter.ofPattern("yyyy/MM/dd"))} 觀察紀錄 (${recordsOnSelectedDate.size})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (recordsOnSelectedDate.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Text(
                            text = "這天還沒有觀察紀錄，點擊右下角「+」新增。",
                            color = Color(0xFF6B7280),
                            modifier = Modifier.padding(20.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                items(recordsOnSelectedDate, key = { it.id }) { rec ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEditRecord(rec) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(rec.mood.badgeColor)
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "${rec.mood.emoji} ${rec.mood.label}",
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 13.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = rec.timeText,
                                        color = Color(0xFF6B7280),
                                        fontSize = 13.sp
                                    )
                                }
                                Text(
                                    text = if (rec.authorRole == UserRole.TEACHER) "教師紀錄" else "家長紀錄",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "情境／來源：${rec.stimulusSource}（${if (rec.hasStimulus) "有受刺激" else "無明顯刺激"}）",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            if (rec.note.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = rec.note,
                                    fontSize = 14.sp,
                                    color = Color(0xFF374151)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MonthCalendarCard(
    currentMonth: YearMonth,
    selectedDate: LocalDate,
    datesWithRecords: Set<LocalDate>,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (LocalDate) -> Unit
) {
    val firstDayOfMonth = currentMonth.atDay(1)
    val daysInMonth = currentMonth.lengthOfMonth()
    // 讓星期一為第一天 (0..6)
    val firstDayOffset = (firstDayOfMonth.dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
    val totalCells = firstDayOffset + daysInMonth
    val rows = (totalCells + 6) / 7

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPreviousMonth) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "上個月")
                }
                Text(
                    text = "${currentMonth.year} 年 ${currentMonth.monthValue} 月",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                IconButton(onClick = onNextMonth) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "下個月")
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("一", "二", "三", "四", "五", "六", "日").forEach { dayName ->
                    Text(
                        text = dayName,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        fontSize = 12.sp,
                        color = Color(0xFF6B7280)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            for (row in 0 until rows) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (col in 0 until 7) {
                        val cellIndex = row * 7 + col
                        val dayNum = cellIndex - firstDayOffset + 1
                        if (dayNum in 1..daysInMonth) {
                            val date = currentMonth.atDay(dayNum)
                            val isSelected = date == selectedDate
                            val hasRecord = date in datesWithRecords

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .padding(2.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                                    )
                                    .border(
                                        width = if (date == LocalDate.now() && !isSelected) 1.dp else 0.dp,
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = CircleShape
                                    )
                                    .clickable { onSelectDate(date) },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = dayNum.toString(),
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                    if (hasRecord) {
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) Color.White else MaterialTheme.colorScheme.primary)
                                        )
                                    }
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddStudentDialog(
    existingIds: Set<String>,
    onDismiss: () -> Unit,
    onConfirm: (name: String, studentId: String, avatarColor: Color) -> Unit
) {
    val palette = listOf(
        Color(0xFFF59E0B),
        Color(0xFF0EA5E9),
        Color(0xFF10B981),
        Color(0xFF8B5CF6),
        Color(0xFFEC4899)
    )
    var name by remember { mutableStateOf("") }
    var studentId by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf(palette.first()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("新增學生", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text("學生姓名") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = studentId,
                    onValueChange = { studentId = it; errorMsg = null },
                    label = { Text("學號（家長登入序號）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("選擇頭像顏色", fontSize = 13.sp, color = Color(0xFF6B7280))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    palette.forEach { color ->
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (color == selectedColor) 3.dp else 0.dp,
                                    color = if (color == selectedColor) Color(0xFF1F2937) else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = color }
                        )
                    }
                }
                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val trimmedId = studentId.trim()
                when {
                    name.isBlank() || trimmedId.isBlank() -> errorMsg = "請填寫姓名與學號"
                    trimmedId in existingIds -> errorMsg = "此學號已存在"
                    else -> onConfirm(name, trimmedId, selectedColor)
                }
            }) {
                Text("新增")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@Composable
fun RecordEditorDialog(
    student: StudentProfile,
    defaultDate: LocalDate,
    authorRole: UserRole,
    existingRecord: ObservationRecord?,
    onDismiss: () -> Unit,
    onSave: (ObservationRecord) -> Unit
) {
    var timeText by remember {
        mutableStateOf(
            existingRecord?.timeText ?: LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
        )
    }
    var hasStimulus by remember { mutableStateOf(existingRecord?.hasStimulus ?: true) }
    var stimulusSource by remember { mutableStateOf(existingRecord?.stimulusSource ?: "") }
    var selectedMood by remember { mutableStateOf(existingRecord?.mood ?: MoodType.CALM) }
    var note by remember { mutableStateOf(existingRecord?.note ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existingRecord == null) "新增觀察紀錄（${student.name}）" else "編輯觀察紀錄",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "日期：${defaultDate.format(DateTimeFormatter.ofPattern("yyyy/MM/dd"))}",
                    fontSize = 13.sp,
                    color = Color(0xFF6B7280)
                )
                OutlinedTextField(
                    value = timeText,
                    onValueChange = { timeText = it },
                    label = { Text("時間 (HH:mm)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("是否受到刺激？", fontSize = 14.sp)
                    Switch(checked = hasStimulus, onCheckedChange = { hasStimulus = it })
                }
                OutlinedTextField(
                    value = stimulusSource,
                    onValueChange = { stimulusSource = it },
                    label = { Text("刺激來源 / 情境") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("情緒狀態", fontSize = 13.sp, color = Color(0xFF6B7280))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MoodType.entries.forEach { mood ->
                        val selected = mood == selectedMood
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) mood.badgeColor else Color(0xFFF3F4F6))
                                .border(
                                    width = if (selected) 2.dp else 0.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedMood = mood }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(mood.emoji, fontSize = 18.sp)
                                Text(mood.label, fontSize = 11.sp)
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("詳細觀察備註") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    ObservationRecord(
                        id = existingRecord?.id ?: "r_${System.currentTimeMillis()}",
                        studentId = student.studentId,
                        date = existingRecord?.date ?: defaultDate,
                        timeText = timeText.ifBlank { "00:00" },
                        hasStimulus = hasStimulus,
                        stimulusSource = stimulusSource.ifBlank { "未填寫情境" },
                        mood = selectedMood,
                        note = note,
                        authorRole = existingRecord?.authorRole ?: authorRole
                    )
                )
            }) {
                Text("儲存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
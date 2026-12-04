package com.example.smarttable

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    SmartTableScreen()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SmartTableScreen() {
    var tableName by remember { mutableStateOf("جدولي الأول") }
    var columnsText by remember { mutableStateOf("الاسم، العمر، المحافظة، الهاتف") }
    var pastedText by remember { mutableStateOf("") }
    var parsed by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var savedRows by remember { mutableStateOf(listOf<Map<String, String>>()) }
    var message by remember { mutableStateOf("أنشئي الأعمدة ثم الصقي بيانات سجل واحد.") }

    val columns = remember(columnsText) {
        columnsText.split(',', '،', '\n').map { it.trim() }.filter { it.isNotBlank() }.distinct()
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(title = { Text("جدولي الذكي") })
        }
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).fillMaxSize()
                .verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("إدارة الجداول بدون إنترنت", style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = tableName, onValueChange = { tableName = it },
                label = { Text("اسم الجدول") }, modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = columnsText, onValueChange = { columnsText = it },
                label = { Text("الأعمدة — افصلي بينها بفاصلة") },
                supportingText = { Text("مثال: الاسم، العمر، المحافظة، الهاتف") },
                modifier = Modifier.fillMaxWidth(), minLines = 2
            )
            HorizontalDivider()
            Text("إدخال سجل جديد", style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = pastedText, onValueChange = { pastedText = it },
                label = { Text("الصقي كليشة المعلومات هنا") },
                placeholder = { Text("الاسم أحمد محمد، العمر ٢٥، المحافظة البصرة...") },
                modifier = Modifier.fillMaxWidth(), minLines = 5
            )
            Button(
                onClick = {
                    parsed = LocalTextParser.parse(pastedText, columns)
                    message = if (parsed.values.any { it.isNotBlank() })
                        "راجعي الحقول قبل الحفظ." else "ما كدرت أتعرف على الحقول. جرّبي كتابة اسم الحقل قبل المعلومة."
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("حلّل النص") }

            if (parsed.isNotEmpty()) {
                Text("مراجعة البيانات", fontWeight = FontWeight.Bold)
                columns.forEach { column ->
                    OutlinedTextField(
                        value = parsed[column].orEmpty(),
                        onValueChange = { value -> parsed = parsed.toMutableMap().apply { put(column, value) } },
                        label = { Text(column) }, modifier = Modifier.fillMaxWidth()
                    )
                }
                Button(
                    onClick = {
                        savedRows = savedRows + parsed
                        parsed = emptyMap()
                        pastedText = ""
                        message = "أُضيف السجل إلى المعاينة الحالية. التخزين الدائم سيُربط بقاعدة Room في الخطوة التالية."
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("تأكيد السجل") }
            }

            HorizontalDivider()
            Text("معاينة: $tableName", fontWeight = FontWeight.Bold)
            Text("عدد السجلات: ${savedRows.size}")
            savedRows.forEachIndexed { index, row ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text("السجل ${index + 1}", fontWeight = FontWeight.Bold)
                        columns.forEach { key ->
                            Text("$key: ${row[key].orEmpty()}")
                        }
                    }
                }
            }
            Text(message, color = MaterialTheme.colorScheme.secondary)
            Text(
                "تنبيه: المحلل الحالي أولي ويعمل محلياً. لا يحتوي هذا الإصدار على نموذج لغوي كامل أو تصدير Excel/PDF بعد.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

private object LocalTextParser {
    fun parse(text: String, columns: List<String>): Map<String, String> {
        val result = columns.associateWith { "" }.toMutableMap()
        val normalized = text.replace('：', ':').replace('؛', '،')
        val chunks = normalized.split('\n', '،', ';', '|')
            .map { it.trim() }.filter { it.isNotBlank() }

        for (chunk in chunks) {
            val splitAt = chunk.indexOf(':').takeIf { it >= 0 }
                ?: chunk.indexOf('=').takeIf { it >= 0 }
            if (splitAt != null) {
                val key = chunk.substring(0, splitAt).trim()
                val value = chunk.substring(splitAt + 1).trim()
                val match = columns.firstOrNull { it.equals(key, ignoreCase = true) }
                if (match != null) result[match] = value
            } else {
                // Match a column name followed by its value, e.g. "العمر 25"
                val match = columns.firstOrNull { chunk.startsWith(it) }
                if (match != null) result[match] = chunk.removePrefix(match).trim(' ', '-', ':')
            }
        }
        return result
    }
}

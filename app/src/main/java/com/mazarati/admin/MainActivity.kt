package com.mazarati.admin

import android.content.Context
import android.os.Bundle
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("admin_prefs", Context.MODE_PRIVATE)

        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme(
                    colorScheme = lightColorScheme(
                        primary = Color(0xFF0D3B2E),
                        secondary = Color(0xFFD4AF37),
                        background = Color(0xFFF7F5EE)
                    )
                ) {
                    var selectedTab by remember { mutableStateOf(0) }
                    var token by remember { mutableStateOf(prefs.getString("gh_token", "") ?: "") }
                    var statusMsg by remember { mutableStateOf("") }
                    val scope = rememberCoroutineScope()

                    var shrineName by remember { mutableStateOf("") }
                    var shrineCity by remember { mutableStateOf("") }
                    var shrineDesc by remember { mutableStateOf("") }
                    var streamUrl by remember { mutableStateOf("") }
                    var notifTitle by remember { mutableStateOf("") }
                    var notifBody by remember { mutableStateOf("") }

                    Scaffold(
                        topBar = {
                            CenterAlignedTopAppBar(
                                title = { Text("لوحة تحكم الأدمن - الكفين", fontWeight = FontWeight.Bold, color = Color.White) },
                                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color(0xFF0D3B2E))
                            )
                        },
                        bottomBar = {
                            NavigationBar {
                                NavigationBarItem(
                                    selected = selectedTab == 0,
                                    onClick = { selectedTab = 0 },
                                    icon = { Icon(Icons.Rounded.AddCircle, null) },
                                    label = { Text("نشر محتوى") }
                                )
                                NavigationBarItem(
                                    selected = selectedTab == 1,
                                    onClick = { selectedTab = 1 },
                                    icon = { Icon(Icons.Rounded.Public, null) },
                                    label = { Text("خريطة المستخدمين") }
                                )
                                NavigationBarItem(
                                    selected = selectedTab == 2,
                                    onClick = { selectedTab = 2 },
                                    icon = { Icon(Icons.Rounded.Key, null) },
                                    label = { Text("ربط GitHub") }
                                )
                            }
                        }
                    ) { pad ->
                        Column(
                            modifier = Modifier
                                .padding(pad)
                                .fillMaxSize()
                                .background(Color(0xFFF7F5EE))
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            when (selectedTab) {
                                0 -> {
                                    Text("إضافة مزار أو بث مباشر للتطبيق", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                    OutlinedTextField(
                                        value = shrineName,
                                        onValueChange = { shrineName = it },
                                        label = { Text("اسم المزار / العنوان") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = shrineCity,
                                        onValueChange = { shrineCity = it },
                                        label = { Text("المدينة / المحافظة") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = shrineDesc,
                                        onValueChange = { shrineDesc = it },
                                        label = { Text("الوصف والتفاصيل") },
                                        modifier = Modifier.fillMaxWidth(),
                                        minLines = 3
                                    )
                                    OutlinedTextField(
                                        value = streamUrl,
                                        onValueChange = { streamUrl = it },
                                        label = { Text("رابط البث المباشر أو يوتيوب (اختياري)") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Button(
                                        onClick = {
                                            if (token.isBlank()) {
                                                statusMsg = "يرجى إدخال توكن GitHub أولاً من تبويب ربط GitHub"
                                                return@Button
                                            }
                                            if (shrineName.isBlank()) {
                                                statusMsg = "يرجى إدخال اسم المزار"
                                                return@Button
                                            }
                                            scope.launch {
                                                statusMsg = "جاري النشر على GitHub..."
                                                val ok = publishToGitHub(token, shrineName, shrineCity, shrineDesc, streamUrl)
                                                statusMsg = if (ok) "تم النشر بنجاح! سيظهر في التطبيق فوراً." else "فشل النشر، تأكد من التوكن والإنترنت."
                                                if (ok) {
                                                    shrineName = ""; shrineCity = ""; shrineDesc = ""; streamUrl = ""
                                                }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Rounded.CloudUpload, null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("نشر في التطبيق الآن")
                                    }
                                    if (statusMsg.isNotBlank()) {
                                        Text(statusMsg, color = Color(0xFF0D3B2E), fontWeight = FontWeight.Bold)
                                    }

                                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                                    Text("إرسال إشعار فوري لجميع المستخدمين", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                    OutlinedTextField(
                                        value = notifTitle,
                                        onValueChange = { notifTitle = it },
                                        label = { Text("عنوان الإشعار") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = notifBody,
                                        onValueChange = { notifBody = it },
                                        label = { Text("نص الإشعار") },
                                        modifier = Modifier.fillMaxWidth(),
                                        minLines = 2
                                    )
                                    Button(
                                        onClick = {
                                            if (token.isBlank() || notifTitle.isBlank()) {
                                                statusMsg = "يرجى إدخال التوكن وعنوان الإشعار"
                                                return@Button
                                            }
                                            scope.launch {
                                                statusMsg = "جاري إرسال الإشعار..."
                                                val ok = publishNotificationToGitHub(token, notifTitle, notifBody)
                                                statusMsg = if (ok) "تم إرسال الإشعار بنجاح!" else "فشل الإرسال"
                                                if (ok) { notifTitle = ""; notifBody = "" }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Rounded.NotificationsActive, null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("إرسال الإشعار الآن")
                                    }
                                }
                                1 -> {
                                    Text("انتشار التطبيق والدول", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                    Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Rounded.LocationOn, null, tint = Color(0xFFD4AF37))
                                                Spacer(Modifier.width(8.dp))
                                                Text("العراق (النجف، كربلاء، بغداد، البصرة)", fontWeight = FontWeight.Bold)
                                            }
                                            Text("يتم تحديث مواقع المستخدمين الجدد تلقائياً عند فتح التطبيق لأول مرة.", fontSize = 13.sp, color = Color.Gray)
                                        }
                                    }
                                }
                                2 -> {
                                    Text("إعدادات الربط مع GitHub", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                    OutlinedTextField(
                                        value = token,
                                        onValueChange = { token = it },
                                        label = { Text("GitHub Personal Access Token") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Button(
                                        onClick = {
                                            prefs.edit().putString("gh_token", token.trim()).apply()
                                            statusMsg = "تم حفظ التوكن بنجاح"
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("حفظ التوكن")
                                    }
                                    if (statusMsg.isNotBlank()) {
                                        Text(statusMsg, color = Color(0xFF0D3B2E), fontWeight = FontWeight.Bold)
                                    }

                                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                                    Text("إرسال إشعار فوري لجميع المستخدمين", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                    OutlinedTextField(
                                        value = notifTitle,
                                        onValueChange = { notifTitle = it },
                                        label = { Text("عنوان الإشعار") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = notifBody,
                                        onValueChange = { notifBody = it },
                                        label = { Text("نص الإشعار") },
                                        modifier = Modifier.fillMaxWidth(),
                                        minLines = 2
                                    )
                                    Button(
                                        onClick = {
                                            if (token.isBlank() || notifTitle.isBlank()) {
                                                statusMsg = "يرجى إدخال التوكن وعنوان الإشعار"
                                                return@Button
                                            }
                                            scope.launch {
                                                statusMsg = "جاري إرسال الإشعار..."
                                                val ok = publishNotificationToGitHub(token, notifTitle, notifBody)
                                                statusMsg = if (ok) "تم إرسال الإشعار بنجاح!" else "فشل الإرسال"
                                                if (ok) { notifTitle = ""; notifBody = "" }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Rounded.NotificationsActive, null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("إرسال الإشعار الآن")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private suspend fun publishToGitHub(
        token: String,
        name: String,
        city: String,
        desc: String,
        streamUrl: String
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val apiUrl = "https://api.github.com/repos/Tyty22g/MazaratiApp/contents/content.json"
            var sha: String? = null
            var rootJson = JSONObject().apply {
                put("shrines", JSONArray())
                put("liveStreams", JSONArray())
                put("youtubeVideos", JSONArray())
            }

            val getConn = URL(apiUrl).openConnection() as HttpURLConnection
            getConn.setRequestProperty("Authorization", "token $token")
            getConn.setRequestProperty("Accept", "application/vnd.github.v3+json")
            if (getConn.responseCode == 200) {
                val resp = JSONObject(getConn.inputStream.bufferedReader().readText())
                sha = resp.getString("sha")
                val decoded = String(Base64.decode(resp.getString("content").replace("\n", ""), Base64.DEFAULT))
                rootJson = JSONObject(decoded)
            }

            val shrines = rootJson.optJSONArray("shrines") ?: JSONArray()
            shrines.put(JSONObject().apply {
                put("id", System.currentTimeMillis().toInt())
                put("name", name)
                put("city", city)
                put("description", desc)
                put("history", desc)
                put("ziyaratTitle", "الزيارة")
                put("liveStreamUrl", streamUrl)
                put("category", "مزاراتنا")
            })
            rootJson.put("shrines", shrines)

            val encoded = Base64.encodeToString(rootJson.toString(2).toByteArray(), Base64.NO_WRAP)
            val body = JSONObject().apply {
                put("message", "Admin update: $name")
                put("content", encoded)
                if (sha != null) put("sha", sha)
            }

            val putConn = URL(apiUrl).openConnection() as HttpURLConnection
            putConn.requestMethod = "PUT"
            putConn.doOutput = true
            putConn.setRequestProperty("Authorization", "token $token")
            putConn.setRequestProperty("Accept", "application/vnd.github.v3+json")
            putConn.outputStream.write(body.toString().toByteArray())
            putConn.responseCode in 200..201
        } catch (_: Exception) {
            false
        }
    }

    private suspend fun publishNotificationToGitHub(
        token: String,
        title: String,
        notifBody: String
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val apiUrl = "https://api.github.com/repos/Tyty22g/MazaratiApp/contents/content.json"
            var sha: String? = null
            var rootJson = JSONObject().apply {
                put("shrines", JSONArray())
                put("liveStreams", JSONArray())
                put("youtubeVideos", JSONArray())
                put("notifications", JSONArray())
            }

            val getConn = URL(apiUrl).openConnection() as HttpURLConnection
            getConn.setRequestProperty("Authorization", "token $token")
            getConn.setRequestProperty("Accept", "application/vnd.github.v3+json")
            if (getConn.responseCode == 200) {
                val resp = JSONObject(getConn.inputStream.bufferedReader().readText())
                sha = resp.getString("sha")
                val decoded = String(Base64.decode(resp.getString("content").replace("\n", ""), Base64.DEFAULT))
                rootJson = JSONObject(decoded)
            }

            val notifs = rootJson.optJSONArray("notifications") ?: JSONArray()
            notifs.put(JSONObject().apply {
                put("id", System.currentTimeMillis())
                put("title", title)
                put("body", notifBody)
            })
            rootJson.put("notifications", notifs)

            val encoded = Base64.encodeToString(rootJson.toString(2).toByteArray(), Base64.NO_WRAP)
            val body = JSONObject().apply {
                put("message", "Admin notification: $title")
                put("content", encoded)
                if (sha != null) put("sha", sha)
            }

            val putConn = URL(apiUrl).openConnection() as HttpURLConnection
            putConn.requestMethod = "PUT"
            putConn.doOutput = true
            putConn.setRequestProperty("Authorization", "token $token")
            putConn.setRequestProperty("Accept", "application/vnd.github.v3+json")
            putConn.outputStream.write(body.toString().toByteArray())
            putConn.responseCode in 200..201
        } catch (_: Exception) {
            false
        }
    }
}

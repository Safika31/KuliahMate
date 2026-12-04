package com.example.kuliahmate

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

data class ClassItem(
    val id: Long, val subject: String, val day: String,
    val start: String, val end: String, val room: String
)

data class TaskItem(
    val id: Long, val title: String, val course: String,
    val description: String, val deadline: Long, val done: Boolean
)

class MainActivity : Activity() {
    private val prefs by lazy {
        getSharedPreferences("kuliahmate_data", MODE_PRIVATE)
    }

    private val classes = mutableListOf<ClassItem>()
    private val tasks = mutableListOf<TaskItem>()

    private lateinit var content: LinearLayout
    private lateinit var summaryClasses: TextView
    private lateinit var summaryTasks: TextView
    private lateinit var navHome: TextView
    private lateinit var navClasses: TextView
    private lateinit var navTasks: TextView

    private var page = "home"

    private val blue = Color.rgb(43, 99, 198)
    private val navy = Color.rgb(28, 43, 67)
    private val pale = Color.rgb(245, 247, 253)
    private val muted = Color.rgb(111, 125, 148)

    private val days = listOf(
        "Senin", "Selasa", "Rabu", "Kamis",
        "Jumat", "Sabtu", "Minggu"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadData()
        createNotificationChannel()
        askNotificationPermission()

        tasks.filter { !it.done }.forEach { item ->
            scheduleReminder(item)
        }

        buildScreen()
        showPage("home")
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(pale)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(22), dp(22), dp(16))
            background = rounded(navy, 0, 0, 22, 22)
        }

        val appName = label("KuliahMate", 26f, Color.WHITE, true)

        val subtitle = label(
            "Atur kuliah, selesaikan tugas tepat waktu.",
            13f,
            0xFFDCE6F7.toInt()
        )

        subtitle.setPadding(0, dp(4), 0, dp(14))

        header.addView(appName)
        header.addView(subtitle)

        val summaryRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val classBox = summaryBox("JADWAL", "0", true)
        val taskBox = summaryBox("TUGAS AKTIF", "0", false)

        summaryClasses = classBox.second
        summaryTasks = taskBox.second

        summaryRow.addView(
            classBox.first,
            LinearLayout.LayoutParams(0, dp(66), 1f).apply {
                marginEnd = dp(6)
            }
        )

        summaryRow.addView(
            taskBox.first,
            LinearLayout.LayoutParams(0, dp(66), 1f).apply {
                marginStart = dp(6)
            }
        )

        header.addView(summaryRow)

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            setPadding(dp(18), dp(14), dp(18), dp(18))
        }

        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        scroll.addView(content)

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(8), dp(8), dp(8))
            setBackgroundColor(Color.WHITE)
            elevation = dp(12).toFloat()
        }

        navHome = navItem("⌂", "Beranda") {
            showPage("home")
        }

        navClasses = navItem("▦", "Jadwal") {
            showPage("classes")
        }

        navTasks = navItem("☷", "Tugas") {
            showPage("tasks")
        }

        bottom.addView(
            navHome,
            LinearLayout.LayoutParams(0, dp(58), 1f)
        )

        bottom.addView(
            navClasses,
            LinearLayout.LayoutParams(0, dp(58), 1f)
        )

        bottom.addView(
            navTasks,
            LinearLayout.LayoutParams(0, dp(58), 1f)
        )

        root.addView(header)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        root.addView(bottom)

        setContentView(root)
    }

    private fun summaryBox(
        title: String,
        value: String,
        first: Boolean
    ): Pair<LinearLayout, TextView> {

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(8), dp(14), dp(8))

            background = rounded(
                if (first) 0xFF3C73CE.toInt()
                else 0xFF365A91.toInt(),
                14
            )
        }

        box.addView(
            label(title, 10f, 0xFFDCE8FF.toInt(), true)
        )

        val number = label(value, 22f, Color.WHITE, true)

        box.addView(number)

        return Pair(box, number)
    }

    private fun navItem(
        symbol: String,
        name: String,
        action: () -> Unit
    ): TextView {

        return TextView(this).apply {
            gravity = Gravity.CENTER
            textSize = 12f
            setLineSpacing(dp(2).toFloat(), 1f)
            setOnClickListener { action() }
            tag = name
        }
    }

    private fun updateNavigation() {
        listOf(navHome, navClasses, navTasks).forEach { item ->

            val selected = when (item.tag as String) {
                "Beranda" -> page == "home"
                "Jadwal" -> page == "classes"
                else -> page == "tasks"
            }

            item.text = when (item.tag as String) {
                "Beranda" -> "⌂\nBeranda"
                "Jadwal" -> "▦\nJadwal"
                else -> "☷\nTugas"
            }

            item.setTextColor(if (selected) blue else muted)

            item.setTypeface(
                null,
                if (selected) Typeface.BOLD else Typeface.NORMAL
            )

            item.textSize = if (selected) 13f else 12f
        }
    }

    private fun showPage(which: String) {
        page = which
        content.removeAllViews()

        summaryClasses.text = classes.size.toString()
        summaryTasks.text = tasks.count { !it.done }.toString()

        updateNavigation()

        when (which) {
            "classes" -> showClasses()
            "tasks" -> showTasks()
            else -> showHome()
        }
    }

    private fun showHome() {
        addHeading(
            "Halo, Mahasiswa! 👋",
            "Semangat menjalani aktivitas kuliahmu."
        )

        val today = todayName()

        sectionTitle("Jadwal kuliah hari ini", today)

        val todays = classes.filter {
            it.day == today
        }.sortedBy { it.start }

        if (todays.isEmpty()) {
            emptyCard(
                "🎓",
                "Belum ada jadwal hari ini",
                "Waktunya bisa kamu gunakan untuk belajar atau beristirahat."
            )
        }

        todays.forEach { item ->
            infoCard(
                "📚",
                item.subject,
                "${item.start} – ${item.end}",
                item.room,
                null
            )
        }

        sectionTitle(
            "Tugas yang perlu diperhatikan",
            "Lihat deadline terdekat"
        )

        val upcoming = tasks
            .filter { !it.done }
            .sortedBy { it.deadline }
            .take(3)

        if (upcoming.isEmpty()) {
            emptyCard(
                "✨",
                "Tidak ada tugas tertunda",
                "Semua tugasmu sudah selesai atau belum ditambahkan."
            )
        }

        upcoming.forEach { item ->
            val date = formatDate(item.deadline)

            infoCard(
                "📝",
                item.title,
                item.course,
                "Deadline: $date",
                if (item.deadline < System.currentTimeMillis())
                    "Terlambat" else null
            ) {
                showPage("tasks")
            }
        }

        primaryButton("Lihat semua jadwal") {
            showPage("classes")
        }

        secondaryButton("Lihat semua tugas") {
            showPage("tasks")
        }
    }

    private fun showClasses() {
        addHeading(
            "Jadwal Kuliah",
            "Atur waktu perkuliahanmu."
        )

        if (classes.isEmpty()) {
            emptyCard(
                "📅",
                "Belum ada jadwal kuliah",
                "Tambahkan jadwal agar kegiatan kuliahmu lebih teratur."
            )
        } else {
            classes.sortedWith(
                compareBy({ days.indexOf(it.day) }, { it.start })
            ).forEach { item ->

                infoCard(
                    "📚",
                    item.subject,
                    "${item.day} • ${item.start} – ${item.end}",
                    item.room,
                    null
                ) {
                    AlertDialog.Builder(this)
                        .setTitle(item.subject)
                        .setMessage(
                            "${item.day}\n" +
                                    "${item.start} – ${item.end}\n" +
                                    item.room
                        )
                        .setPositiveButton("Hapus jadwal") { _, _ ->
                            classes.removeAll { it.id == item.id }
                            saveData()
                            showPage("classes")
                        }
                        .setNegativeButton("Tutup", null)
                        .show()
                }
            }
        }

        primaryButton("+ Tambah Jadwal Kuliah") {
            showClassDialog()
        }
    }

    private fun showTasks() {
        addHeading(
            "Daftar Tugas",
            "Catat tugas dan pantau deadline-nya."
        )

        val pending = tasks
            .filter { !it.done }
            .sortedBy { it.deadline }

        val completed = tasks
            .filter { it.done }
            .sortedBy { it.deadline }

        sectionTitle("Belum selesai", "${pending.size} tugas")

        if (pending.isEmpty()) {
            emptyCard(
                "🎉",
                "Tidak ada tugas tertunda",
                "Kamu sedang tidak memiliki tugas yang belum selesai."
            )
        }

        pending.forEach { item ->
            val date = formatDate(item.deadline)
            val late = item.deadline < System.currentTimeMillis()

            infoCard(
                "📝",
                item.title,
                item.course,
                "Deadline: $date",
                if (late) "Terlambat" else "Belum selesai"
            ) {
                taskOptions(item)
            }
        }

        sectionTitle("Sudah selesai", "${completed.size} tugas")

        if (completed.isEmpty()) {
            emptyCard(
                "✓",
                "Belum ada tugas selesai",
                "Tugas yang sudah kamu selesaikan akan muncul di sini."
            )
        } else {
            completed.forEach { item ->
                infoCard(
                    "✅",
                    item.title,
                    item.course,
                    "Deadline: ${formatDate(item.deadline)}",
                    "Selesai"
                ) {
                    taskOptions(item)
                }
            }
        }

        primaryButton("+ Tambah Tugas") {
            showTaskDialog()
        }
    }

    private fun taskOptions(item: TaskItem) {
        val options = arrayOf(
            if (item.done)
                "Tandai belum selesai"
            else
                "Tandai selesai",
            "Hapus tugas"
        )

        AlertDialog.Builder(this)
            .setTitle(item.title)
            .setItems(options) { _, choice ->

                if (choice == 0) {
                    val index = tasks.indexOfFirst {
                        it.id == item.id
                    }

                    if (index >= 0) {
                        val updated = item.copy(done = !item.done)
                        tasks[index] = updated

                        if (updated.done) {
                            cancelReminder(item.id)
                        } else {
                            scheduleReminder(updated)
                        }
                    }
                } else {
                    tasks.removeAll { it.id == item.id }
                    cancelReminder(item.id)
                }

                saveData()
                showPage("tasks")
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun addHeading(title: String, subtitle: String) {
        content.addView(
            label(title, 22f, navy, true)
        )

        content.addView(
            label(subtitle, 13f, muted).apply {
                setPadding(0, dp(3), 0, dp(14))
            }
        )
    }

    private fun sectionTitle(title: String, detail: String) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(12), 0, dp(8))
        }

        row.addView(
            label(title, 16f, navy, true),
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        row.addView(
            label(detail, 11f, muted)
        )

        content.addView(row)
    }

    private fun infoCard(
        icon: String,
        title: String,
        line1: String,
        line2: String,
        badge: String?,
        action: (() -> Unit)? = null
    ) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(13), dp(13), dp(13), dp(13))
            background = rounded(Color.WHITE, 16)
            elevation = dp(2).toFloat()

            if (action != null) {
                setOnClickListener { action() }
            }
        }

        val iconView = TextView(this).apply {
            text = icon
            textSize = 23f
            gravity = Gravity.CENTER
            background = rounded(0xFFEAF0FF.toInt(), 12)
        }

        card.addView(
            iconView,
            LinearLayout.LayoutParams(dp(46), dp(46)).apply {
                marginEnd = dp(12)
            }
        )

        val details = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        details.addView(
            label(title, 15f, navy, true)
        )

        details.addView(
            label(line1, 12f, muted).apply {
                setPadding(0, dp(3), 0, dp(2))
            }
        )

        details.addView(
            label(line2, 12f, muted)
        )

        card.addView(
            details,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        if (!badge.isNullOrBlank()) {
            val badgeView = TextView(this).apply {
                text = badge
                textSize = 10f

                setTextColor(
                    if (badge == "Terlambat")
                        0xFFB54747.toInt()
                    else
                        0xFF2864C5.toInt()
                )

                setPadding(
                    dp(7), dp(5), dp(7), dp(5)
                )

                background = rounded(
                    if (badge == "Terlambat")
                        0xFFFFEAEA.toInt()
                    else
                        0xFFEAF0FF.toInt(),
                    9
                )
            }

            card.addView(badgeView)
        }

        content.addView(
            card,
            LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(9)
            }
        )
    }

    private fun emptyCard(
        icon: String,
        title: String,
        message: String
    ) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(22), dp(18), dp(22))
            background = rounded(Color.WHITE, 16)
        }

        box.addView(
            label(icon, 27f, blue, true)
        )

        box.addView(
            label(title, 14f, navy, true).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(6), 0, dp(4))
            }
        )

        box.addView(
            label(message, 12f, muted).apply {
                gravity = Gravity.CENTER
            }
        )

        content.addView(
            box,
            LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(10)
            }
        )
    }

    private fun primaryButton(
        text: String,
        action: () -> Unit
    ) {
        val button = Button(this).apply {
            this.text = text
            textSize = 13f
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = rounded(blue, 13)
            setOnClickListener { action() }
        }

        content.addView(
            button,
            LinearLayout.LayoutParams(-1, dp(50)).apply {
                topMargin = dp(9)
                bottomMargin = dp(5)
            }
        )
    }

    private fun secondaryButton(
        text: String,
        action: () -> Unit
    ) {
        val button = Button(this).apply {
            this.text = text
            textSize = 13f
            isAllCaps = false
            setTextColor(blue)
            background = rounded(0xFFE8EFFF.toInt(), 13)
            setOnClickListener { action() }
        }

        content.addView(
            button,
            LinearLayout.LayoutParams(-1, dp(48)).apply {
                topMargin = dp(4)
                bottomMargin = dp(8)
            }
        )
    }

    private fun label(
        text: String,
        size: Float,
        color: Int,
        bold: Boolean = false
    ) = TextView(this).apply {
        this.text = text
        textSize = size
        setTextColor(color)

        if (bold) {
            setTypeface(null, Typeface.BOLD)
        }
    }

    private fun rounded(
        color: Int,
        radius: Int,
        tl: Int = radius,
        tr: Int = radius,
        br: Int = radius,
        bl: Int = radius
    ): GradientDrawable {

        return GradientDrawable().apply {
            setColor(color)

            cornerRadii = floatArrayOf(
                dp(tl).toFloat(), dp(tl).toFloat(),
                dp(tr).toFloat(), dp(tr).toFloat(),
                dp(br).toFloat(), dp(br).toFloat(),
                dp(bl).toFloat(), dp(bl).toFloat()
            )
        }
    }

    private fun dp(value: Int): Int {
        return (
                value * resources.displayMetrics.density
                ).toInt()
    }

    private fun input(hintText: String) = EditText(this).apply {
        hint = hintText
        textSize = 14f
        setSingleLine(true)
    }

    private fun showClassDialog() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(8), dp(22), 0)
        }

        val subject = input("Nama mata kuliah")
        val room = input("Ruangan")

        val day = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_dropdown_item,
                days
            )
        }

        val start = input("Jam mulai (contoh 08:00)")
        val end = input("Jam selesai (contoh 09:40)")

        box.addView(subject)
        box.addView(day)
        box.addView(start)
        box.addView(end)
        box.addView(room)

        AlertDialog.Builder(this)
            .setTitle("Tambah Jadwal Kuliah")
            .setView(box)
            .setPositiveButton("Simpan") { _, _ ->

                val name = subject.text.toString().trim()
                val st = start.text.toString().trim()
                val en = end.text.toString().trim()

                if (name.isEmpty() || st.isEmpty() || en.isEmpty()) {
                    toast("Nama mata kuliah dan jam wajib diisi.")
                } else {
                    classes.add(
                        ClassItem(
                            System.currentTimeMillis(),
                            name,
                            day.selectedItem.toString(),
                            st,
                            en,
                            room.text.toString().ifBlank {
                                "Ruangan belum diisi"
                            }
                        )
                    )

                    saveData()
                    showPage("classes")
                    toast("Jadwal berhasil disimpan.")
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showTaskDialog() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(8), dp(22), 0)
        }

        val title = input("Nama tugas")
        val course = input("Nama mata kuliah")

        val desc = EditText(this).apply {
            hint = "Deskripsi (opsional)"
            textSize = 14f
            minLines = 2
        }

        val deadline = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }

        val dateLabel = label("", 14f, navy).apply {
            setPadding(0, dp(12), 0, dp(12))
        }

        fun updateLabel() {
            dateLabel.text =
                "Deadline: ${formatDate(deadline.timeInMillis)}"
        }

        val choose = Button(this).apply {
            text = "Pilih tanggal & waktu"
            isAllCaps = false
        }

        choose.setOnClickListener {
            DatePickerDialog(
                this,
                { _, year, month, day ->

                    deadline.set(Calendar.YEAR, year)
                    deadline.set(Calendar.MONTH, month)
                    deadline.set(Calendar.DAY_OF_MONTH, day)

                    TimePickerDialog(
                        this,
                        { _, hour, minute ->

                            deadline.set(Calendar.HOUR_OF_DAY, hour)
                            deadline.set(Calendar.MINUTE, minute)

                            updateLabel()

                        },
                        deadline.get(Calendar.HOUR_OF_DAY),
                        deadline.get(Calendar.MINUTE),
                        true
                    ).show()

                },
                deadline.get(Calendar.YEAR),
                deadline.get(Calendar.MONTH),
                deadline.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        updateLabel()

        box.addView(title)
        box.addView(course)
        box.addView(desc)
        box.addView(dateLabel)
        box.addView(choose)

        AlertDialog.Builder(this)
            .setTitle("Tambah Tugas")
            .setView(box)
            .setPositiveButton("Simpan") { _, _ ->

                val name = title.text.toString().trim()
                val subject = course.text.toString().trim()

                if (name.isEmpty() || subject.isEmpty()) {
                    toast("Nama tugas dan mata kuliah wajib diisi.")
                } else {

                    val item = TaskItem(
                        System.currentTimeMillis(),
                        name,
                        subject,
                        desc.text.toString().trim(),
                        deadline.timeInMillis,
                        false
                    )

                    tasks.add(item)
                    saveData()
                    scheduleReminder(item)
                    showPage("tasks")

                    toast("Tugas berhasil disimpan.")
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun todayName(): String {
        return when (
            Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        ) {
            Calendar.MONDAY -> "Senin"
            Calendar.TUESDAY -> "Selasa"
            Calendar.WEDNESDAY -> "Rabu"
            Calendar.THURSDAY -> "Kamis"
            Calendar.FRIDAY -> "Jumat"
            Calendar.SATURDAY -> "Sabtu"
            else -> "Minggu"
        }
    }

    private fun formatDate(time: Long): String {
        return SimpleDateFormat(
            "dd MMM yyyy, HH:mm",
            Locale("id", "ID")
        ).format(Date(time))
    }

    private fun toast(message: String) {
        Toast.makeText(
            this,
            message,
            Toast.LENGTH_SHORT
        ).show()
    }

    @Deprecated("Deprecated in Android")
    override fun onBackPressed() {
        if (page != "home") {
            showPage("home")
        } else {
            super.onBackPressed()
        }
    }

    private fun saveData() {
        val classArray = JSONArray()

        classes.forEach {
            classArray.put(
                JSONObject()
                    .put("id", it.id)
                    .put("subject", it.subject)
                    .put("day", it.day)
                    .put("start", it.start)
                    .put("end", it.end)
                    .put("room", it.room)
            )
        }

        val taskArray = JSONArray()

        tasks.forEach {
            taskArray.put(
                JSONObject()
                    .put("id", it.id)
                    .put("title", it.title)
                    .put("course", it.course)
                    .put("description", it.description)
                    .put("deadline", it.deadline)
                    .put("done", it.done)
            )
        }

        prefs.edit()
            .putString("classes", classArray.toString())
            .putString("tasks", taskArray.toString())
            .apply()
    }

    private fun loadData() {
        try {
            val classArray = JSONArray(
                prefs.getString("classes", "[]")
            )

            for (i in 0 until classArray.length()) {
                val obj = classArray.getJSONObject(i)

                classes.add(
                    ClassItem(
                        obj.getLong("id"),
                        obj.getString("subject"),
                        obj.getString("day"),
                        obj.getString("start"),
                        obj.getString("end"),
                        obj.getString("room")
                    )
                )
            }

            val taskArray = JSONArray(
                prefs.getString("tasks", "[]")
            )

            for (i in 0 until taskArray.length()) {
                val obj = taskArray.getJSONObject(i)

                tasks.add(
                    TaskItem(
                        obj.getLong("id"),
                        obj.getString("title"),
                        obj.getString("course"),
                        obj.optString("description"),
                        obj.getLong("deadline"),
                        obj.optBoolean("done")
                    )
                )
            }

        } catch (_: Exception) {
            classes.clear()
            tasks.clear()
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val channel = NotificationChannel(
                "task_reminders",
                "Pengingat Tugas",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description =
                    "Pengingat satu jam sebelum deadline tugas"
            }

            getSystemService(
                NotificationManager::class.java
            ).createNotificationChannel(channel)
        }
    }

    private fun askNotificationPermission() {
        if (
            Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                100
            )
        }
    }

    private fun scheduleReminder(item: TaskItem) {
        if (item.done) return

        val trigger = item.deadline - 60 * 60 * 1000L

        if (trigger <= System.currentTimeMillis()) {
            toast("Pengingat tidak dijadwalkan karena waktu pengingat sudah lewat.")
            return
        }

        val intent = Intent(this, ReminderReceiver::class.java).apply {
            putExtra("title", item.title)
            putExtra("course", item.course)
            putExtra("id", item.id.toInt())
        }

        val pending = PendingIntent.getBroadcast(
            this,
            item.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarm = getSystemService(ALARM_SERVICE) as AlarmManager

        alarm.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            trigger,
            pending
        )

        toast("Pengingat berhasil dijadwalkan.")
    }

    private fun cancelReminder(id: Long) {
        val intent = Intent(
            this,
            ReminderReceiver::class.java
        )

        val pending = PendingIntent.getBroadcast(
            this,
            id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        (
                getSystemService(ALARM_SERVICE) as AlarmManager
                ).cancel(pending)
    }
}


class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent
    ) {
        android.util.Log.d(
            "KuliahMateReminder",
            "ReminderReceiver berhasil dipanggil!"
        )

        val title = intent.getStringExtra("title") ?: "Tugas"
        val course = intent.getStringExtra("course") ?: "KuliahMate"
        val id = intent.getIntExtra("id", 1)

        val manager = context.getSystemService(
            Context.NOTIFICATION_SERVICE
        ) as NotificationManager

        // Periksa izin notifikasi
        if (
            Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            android.util.Log.e(
                "KuliahMateReminder",
                "Izin notifikasi belum diberikan!"
            )
            return
        }

        // Periksa apakah notifikasi aplikasi aktif
        if (!manager.areNotificationsEnabled()) {
            android.util.Log.e(
                "KuliahMateReminder",
                "Notifikasi aplikasi sedang diblokir!"
            )
            return
        }

        // Periksa channel notifikasi
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = manager.getNotificationChannel("task_reminders")

            if (channel == null || channel.importance == NotificationManager.IMPORTANCE_NONE) {
                android.util.Log.e(
                    "KuliahMateReminder",
                    "Channel notifikasi tidak aktif!"
                )
                return
            }
        }

        val builder = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(context, "task_reminders")
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context)
        }

        val notification = builder
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Pengingat deadline tugas")
            .setContentText("$title • $course (1 jam lagi)")
            .setAutoCancel(true)
            .build()

        manager.notify(id, notification)

        android.util.Log.d(
            "KuliahMateReminder",
            "Notifikasi berhasil dikirim ke NotificationManager!"
        )
    }
}

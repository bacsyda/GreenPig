package com.dat.greenpig

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Goal(
    val id: Long,
    val name: String,
    val target: Long,
    val image: String?,
    val spent: Long = 0,
    val doneAt: Long = 0,
)

data class Txn(
    val id: Long,
    val time: Long,
    val amount: Long,
    val reason: String,
    val after: Long,
    val forGoal: Boolean = false,
)

fun money(n: Long): String {
    val sym = DecimalFormatSymbols(Locale.US).apply { groupingSeparator = '.'; decimalSeparator = ',' }
    return DecimalFormat("#,##0", sym).format(n) + " ₫"
}

fun fmtDateTime(t: Long): String = SimpleDateFormat("dd/MM/yyyy · HH:mm", Locale.getDefault()).format(Date(t))
fun fmtDate(t: Long): String = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(t))

class GoalsVM(app: Application) : AndroidViewModel(app) {
    private val file = File(app.filesDir, "data.json")

    var balance by mutableLongStateOf(0L)
        private set
    val active = mutableStateListOf<Goal>()
    val done = mutableStateListOf<Goal>()
    val txns = mutableStateListOf<Txn>()

    init { load() }

    fun move(from: Int, to: Int) {
        if (from in active.indices && to in active.indices) active.add(to, active.removeAt(from))
    }

    fun commit() = save()

    fun addGoal(name: String, target: Long, uri: Uri?) {
        val id = System.currentTimeMillis()
        var img: String? = null
        if (uri != null) {
            runCatching {
                val ctx = getApplication<Application>()
                ctx.contentResolver.openInputStream(uri)?.use { input ->
                    File(ctx.filesDir, "img_$id.jpg").outputStream().use { input.copyTo(it) }
                    img = "img_$id.jpg"
                }
            }
        }
        active.add(Goal(id, name.trim(), target, img))
        save()
    }

    private fun copyImage(uri: Uri): String? {
        val ctx = getApplication<Application>()
        val name = "img_${System.currentTimeMillis()}.jpg"
        return runCatching {
            ctx.contentResolver.openInputStream(uri)?.use { input ->
                File(ctx.filesDir, name).outputStream().use { input.copyTo(it) }
                name
            }
        }.getOrNull()
    }

    private fun removeImage(name: String?) {
        if (name != null) File(getApplication<Application>().filesDir, name).delete()
    }

    fun updateGoal(g: Goal, name: String, target: Long, uri: Uri?) {
        val i = active.indexOfFirst { it.id == g.id }
        if (i < 0) return
        var img = g.image
        if (uri != null) {
            val n = copyImage(uri)
            if (n != null) { removeImage(g.image); img = n }
        }
        active[i] = g.copy(name = name.trim(), target = target, image = img)
        save()
    }

    fun deleteGoal(g: Goal) {
        active.removeAll { it.id == g.id }
        removeImage(g.image)
        save()
    }

    fun deleteDone(g: Goal) {
        done.removeAll { it.id == g.id }
        removeImage(g.image)
        save()
    }

    fun adjust(signed: Long, reason: String) {
        balance += signed
        val now = System.currentTimeMillis()
        txns.add(0, Txn(now, now, signed, reason.trim(), balance))
        save()
    }

    fun complete(g: Goal, spent: Long) {
        val now = System.currentTimeMillis()
        active.remove(g)
        done.add(0, g.copy(spent = spent, doneAt = now))
        balance -= spent
        txns.add(0, Txn(now, now, -spent, "Hoàn thành: ${g.name}", balance, true))
        save()
    }

    private fun goals(a: JSONArray) = (0 until a.length()).map {
        val j = a.getJSONObject(it)
        Goal(
            j.getLong("id"), j.getString("name"), j.getLong("target"),
            if (j.isNull("image")) null else j.getString("image"),
            j.optLong("spent"), j.optLong("doneAt"),
        )
    }

    private fun load() {
        if (!file.exists()) return
        runCatching {
            val o = JSONObject(file.readText())
            balance = o.optLong("balance")
            active.addAll(goals(o.getJSONArray("active")))
            done.addAll(goals(o.getJSONArray("done")))
            val t = o.getJSONArray("txns")
            for (i in 0 until t.length()) {
                val j = t.getJSONObject(i)
                txns.add(Txn(j.getLong("id"), j.getLong("time"), j.getLong("amount"), j.getString("reason"), j.getLong("after"), j.optBoolean("forGoal")))
            }
        }
    }

    private fun save() {
        fun arr(l: List<Goal>) = JSONArray().apply {
            l.forEach {
                put(
                    JSONObject().put("id", it.id).put("name", it.name).put("target", it.target)
                        .put("image", it.image ?: JSONObject.NULL).put("spent", it.spent).put("doneAt", it.doneAt)
                )
            }
        }
        val o = JSONObject()
        o.put("balance", balance)
        o.put("active", arr(active))
        o.put("done", arr(done))
        o.put("txns", JSONArray().apply {
            txns.forEach {
                put(
                    JSONObject().put("id", it.id).put("time", it.time).put("amount", it.amount)
                        .put("reason", it.reason).put("after", it.after).put("forGoal", it.forGoal)
                )
            }
        })
        file.writeText(o.toString())
    }
}

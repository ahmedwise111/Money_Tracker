package com.expensetracker.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.unit.dp
import com.expensetracker.app.data.Category
import com.expensetracker.app.data.TrendPoint
import java.util.Locale

val chartPalette = listOf(Color(0xFF3F51B5), Color(0xFFE91E63), Color(0xFF4CAF50), Color(0xFFFF9800), Color(0xFF00BCD4),
    Color(0xFF9C27B0), Color(0xFF795548), Color(0xFF607D8B), Color(0xFFCDDC39), Color(0xFFF44336), Color(0xFF009688), Color(0xFF8BC34A))

fun f3(d: Double): String = String.format(Locale.US, "%.3f", d)

@Composable
fun LineChart(points: List<TrendPoint>, modifier: Modifier = Modifier) {
    if (points.isEmpty()) { Text("No spending in this period", modifier = modifier); return }
    val max = points.maxOf { it.amount }.coerceAtLeast(0.001)
    Column(modifier) {
        Text("Peak: ${f3(max)} BHD", style = MaterialTheme.typography.labelSmall)
        Canvas(Modifier.fillMaxWidth().height(180.dp).padding(8.dp)) {
            val stepX = if (points.size > 1) size.width / (points.size - 1) else 0f
            drawLine(Color.Gray, Offset(0f, size.height), Offset(size.width, size.height), 2f)
            val pts = points.mapIndexed { i, p -> Offset(if (points.size == 1) size.width / 2 else i * stepX, size.height - (p.amount / max * size.height).toFloat()) }
            for (i in 0 until pts.size - 1) drawLine(chartPalette[0], pts[i], pts[i + 1], 5f)
            pts.forEach { drawCircle(chartPalette[0], 7f, it) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(points.first().label, style = MaterialTheme.typography.labelSmall)
            if (points.size > 2) Text(points[points.size / 2].label, style = MaterialTheme.typography.labelSmall)
            if (points.size > 1) Text(points.last().label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun PieChart(totals: List<Pair<String, Double>>, modifier: Modifier = Modifier) {
    if (totals.isEmpty()) { Text("No spending in this period", modifier = modifier); return }
    val sum = totals.sumOf { it.second }.coerceAtLeast(0.0001)
    Column(modifier) {
        Canvas(Modifier.size(200.dp).align(Alignment.CenterHorizontally)) {
            var start = -90f
            totals.forEachIndexed { i, t ->
                val sweep = (t.second / sum * 360).toFloat()
                drawArc(chartPalette[i % chartPalette.size], start, sweep, true); start += sweep
            }
        }
        Spacer(Modifier.height(8.dp))
        totals.forEachIndexed { i, t ->
            Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(12.dp).background(chartPalette[i % chartPalette.size], CircleShape))
                Text("  ${Category.display(t.first)}: ${f3(t.second)} BHD (${String.format(Locale.US, "%.1f", t.second / sum * 100)}%)")
            }
        }
    }
}

/** Month graph: solid = counted spending, grey = incl. excluded transfers, dashed blue = projection, red = budget. */
@Composable
fun BudgetChart(counted: List<Double>, withExcluded: List<Double>, budget: Double, projected: Double, daysInMonth: Int, modifier: Modifier = Modifier) {
    if (counted.isEmpty()) return
    val max = maxOf(budget, projected, withExcluded.lastOrNull() ?: 0.0, 0.001) * 1.05
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(170.dp).padding(8.dp)) {
            val w = size.width; val h = size.height
            fun x(day: Int) = (day - 1).toFloat() / (daysInMonth - 1).coerceAtLeast(1) * w
            fun y(v: Double) = h - (v / max * h).toFloat()
            drawLine(Color.Gray, Offset(0f, h), Offset(w, h), 2f)
            if (budget > 0) drawLine(Color(0xFFC62828), Offset(0f, y(budget)), Offset(w, y(budget)), 3f)
            val dash = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
            if (withExcluded.lastOrNull() != counted.last())
                for (i in 0 until withExcluded.size - 1) drawLine(Color(0xFF9E9E9E), Offset(x(i + 1), y(withExcluded[i])), Offset(x(i + 2), y(withExcluded[i + 1])), 4f)
            for (i in 0 until counted.size - 1) drawLine(chartPalette[0], Offset(x(i + 1), y(counted[i])), Offset(x(i + 2), y(counted[i + 1])), 5f)
            drawLine(chartPalette[0], Offset(x(counted.size), y(counted.last())), Offset(x(daysInMonth), y(projected)), 4f, pathEffect = dash)
        }
        Text("Blue = counted spending • dashed = projection • red = budget" +
            (if (withExcluded.lastOrNull() != counted.last()) " • grey = incl. excluded transfers" else ""), style = MaterialTheme.typography.labelSmall)
    }
}

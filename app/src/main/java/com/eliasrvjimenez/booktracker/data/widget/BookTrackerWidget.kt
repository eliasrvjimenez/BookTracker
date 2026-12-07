package com.eliasrvjimenez.booktracker.data.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.eliasrvjimenez.booktracker.MainActivity
import com.eliasrvjimenez.booktracker.data.db.BookDatabase
import com.eliasrvjimenez.booktracker.data.db.BookEntity

class BookTrackerWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val database = BookDatabase.getDatabase(context)
        val mostRecentBook = database.bookDao().getMostRecentBookOneShot()

        provideContent {
            GlanceTheme {
                WidgetContent(context = context, book = mostRecentBook)
            }
        }
    }
}

@Composable
fun WidgetContent(context: Context, book: BookEntity?) {
    val clickIntent = if (book != null) {
        Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = Uri.parse("booktracker://detail/${book.id}")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
    } else {
        Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
    }

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.primaryContainer)
            .padding(12.dp)
            .clickable(actionStartActivity(clickIntent)),
        contentAlignment = Alignment.Center
    ) {
        if (book == null) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "BookTracker",
                    style = TextStyle(
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = GlanceTheme.colors.onPrimaryContainer
                    )
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = "No books read yet. Tap to open app!",
                    style = TextStyle(
                        fontSize = 12.sp,
                        color = GlanceTheme.colors.onPrimaryContainer
                    )
                )
            }
        } else {
            val progress = if (book.totalPages > 0) book.currentPage.toFloat() / book.totalPages.toFloat() else 0f
            val pctInt = (progress * 100).toInt().coerceIn(0, 100)

            Row(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .padding(end = 8.dp)
                ) {
                    Text(
                        text = "MOST RECENTLY READ",
                        style = TextStyle(
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = GlanceTheme.colors.primary
                        )
                    )
                    Spacer(modifier = GlanceModifier.height(2.dp))

                    Text(
                        text = book.title,
                        style = TextStyle(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = GlanceTheme.colors.onPrimaryContainer
                        ),
                        maxLines = 2
                    )

                    Text(
                        text = "by ${book.authors}",
                        style = TextStyle(
                            fontSize = 12.sp,
                            color = GlanceTheme.colors.onPrimaryContainer
                        ),
                        maxLines = 1
                    )

                    Spacer(modifier = GlanceModifier.height(8.dp))

                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Page ${book.currentPage} of ${book.totalPages} ($pctInt%)",
                            style = TextStyle(
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp,
                                color = GlanceTheme.colors.onPrimaryContainer
                            )
                        )
                    }

                    Spacer(modifier = GlanceModifier.height(4.dp))

                    LinearProgressIndicator(
                        progress = progress.coerceIn(0f, 1f),
                        modifier = GlanceModifier.fillMaxWidth().height(6.dp)
                    )
                }
            }
        }
    }
}

class BookTrackerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BookTrackerWidget()
}

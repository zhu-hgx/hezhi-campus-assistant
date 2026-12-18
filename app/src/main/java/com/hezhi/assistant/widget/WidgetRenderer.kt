package com.hezhi.assistant.widget

import android.content.Context
import android.view.View
import android.widget.RemoteViews
import com.hezhi.assistant.R
import java.time.format.DateTimeFormatter

object WidgetRenderer {
    private val TIME_FMT = DateTimeFormatter.ofPattern("HH:mm")
    private val BAR_RES = intArrayOf(
        R.drawable.widget_bar_0, R.drawable.widget_bar_1, R.drawable.widget_bar_2,
        R.drawable.widget_bar_3, R.drawable.widget_bar_4, R.drawable.widget_bar_5,
    )
    private val DOT_IDS = intArrayOf(
        R.id.wg_dot_0, R.id.wg_dot_1, R.id.wg_dot_2, R.id.wg_dot_3,
    )

    fun renderSchedule2x2(context: Context, snap: WidgetSnapshot): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_schedule_2x2)
        bindCompactBoard(context, views, snap.board, R.id.widget_root)
        return views
    }

    private fun bindCompactBoard(
        context: Context,
        views: RemoteViews,
        board: WidgetDayBoard,
        clickViewId: Int,
    ) {
        views.setTextViewText(R.id.wg_header_left, board.headerLeftShort)
        views.setTextViewText(R.id.wg_header_right, board.headerRight)
        views.setViewVisibility(R.id.wg_header_right, if (board.headerRight.isBlank()) View.GONE else View.VISIBLE)
        views.setOnClickPendingIntent(clickViewId, WidgetClicks.openApp(context))
        val courses = board.courses
        if (courses.isEmpty()) {
            views.setViewVisibility(R.id.wg_content_course, View.GONE)
            views.setViewVisibility(R.id.wg_content_empty, View.VISIBLE)
            views.setTextViewText(R.id.wg_empty_text, board.emptyText.ifBlank { "今日暂无课程" })
            return
        }
        val first = courses.first()
        views.setViewVisibility(R.id.wg_content_course, View.VISIBLE)
        views.setViewVisibility(R.id.wg_content_empty, View.GONE)
        views.setTextViewText(R.id.wg2_title, first.name)
        views.setTextViewText(R.id.wg2_time, "${first.start.format(TIME_FMT)}-${first.end.format(TIME_FMT)}")
        if (first.place.isNotBlank()) {
            views.setViewVisibility(R.id.wg2_room_row, View.VISIBLE)
            views.setTextViewText(R.id.wg2_room, first.place)
        } else {
            views.setViewVisibility(R.id.wg2_room_row, View.GONE)
        }
        bindFooter(views, (courses.size - 1).coerceAtLeast(0))
    }

    fun renderSchedule4x2(context: Context, snap: WidgetSnapshot): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_schedule_4x2)
        val board = snap.board
        views.setTextViewText(R.id.wg_header_left, board.headerLeft)
        views.setTextViewText(R.id.wg_header_right, board.headerRight)
        views.setViewVisibility(R.id.wg_header_right, if (board.headerRight.isBlank()) View.GONE else View.VISIBLE)
        views.setOnClickPendingIntent(R.id.widget_root, WidgetClicks.openApp(context))
        val courses = board.courses
        if (courses.isEmpty()) {
            views.setViewVisibility(R.id.wg_list_container, View.GONE)
            views.setViewVisibility(R.id.wg_footer, View.GONE)
            views.setViewVisibility(R.id.wg_content_empty, View.VISIBLE)
            views.setTextViewText(R.id.wg_empty_text, board.emptyText.ifBlank { "今日暂无课程" })
            return views
        }
        views.setViewVisibility(R.id.wg_list_container, View.VISIBLE)
        views.setViewVisibility(R.id.wg_content_empty, View.GONE)
        bindRow(views, 0, courses[0])
        if (courses.size >= 2) {
            bindRow(views, 1, courses[1])
        } else {
            showEmptySecondRow(views)
        }
        bindFooter(views, (courses.size - 2).coerceAtLeast(0))
        return views
    }

    private fun bindRow(views: RemoteViews, row: Int, course: WidgetCourse) {
        val prefix = if (row == 0) R.id.wg_row_0 else R.id.wg_row_1
        views.setViewVisibility(prefix, View.VISIBLE)
        val ids = if (row == 0) RowIds(
            R.id.wg_row_0_times, R.id.wg_row_0_start, R.id.wg_row_0_end,
            R.id.wg_row_0_bar, R.id.wg_row_0_info, R.id.wg_row_0_title, R.id.wg_row_0_sub,
        ) else RowIds(
            R.id.wg_row_1_times, R.id.wg_row_1_start, R.id.wg_row_1_end,
            R.id.wg_row_1_bar, R.id.wg_row_1_info, R.id.wg_row_1_title, R.id.wg_row_1_sub,
        )
        views.setViewVisibility(ids.times, View.VISIBLE)
        views.setViewVisibility(ids.bar, View.VISIBLE)
        views.setViewVisibility(ids.info, View.VISIBLE)
        views.setTextViewText(ids.start, course.start.format(TIME_FMT))
        views.setTextViewText(ids.end, course.end.format(TIME_FMT))
        views.setInt(ids.bar, "setBackgroundResource", BAR_RES[course.colorIndex.coerceIn(BAR_RES.indices)])
        views.setTextViewText(ids.title, course.name)
        val parts = buildList {
            add(course.periodText)
            if (course.place.isNotBlank()) add(course.place)
            if (course.teacher.isNotBlank()) add(course.teacher)
        }
        views.setTextViewText(ids.sub, parts.joinToString(" | "))
    }

    private fun showEmptySecondRow(views: RemoteViews) {
        views.setViewVisibility(R.id.wg_row_1, View.VISIBLE)
        views.setViewVisibility(R.id.wg_row_1_times, View.INVISIBLE)
        views.setViewVisibility(R.id.wg_row_1_bar, View.INVISIBLE)
        views.setViewVisibility(R.id.wg_row_1_info, View.INVISIBLE)
    }

    private fun bindFooter(views: RemoteViews, extraCount: Int) {
        if (extraCount <= 0) {
            views.setViewVisibility(R.id.wg_footer, View.GONE)
            return
        }
        views.setViewVisibility(R.id.wg_footer, View.VISIBLE)
        views.setTextViewText(R.id.wg_more_text, "其他 ${extraCount} 节课程")
        val dots = extraCount.coerceIn(1, DOT_IDS.size)
        for (i in DOT_IDS.indices) {
            views.setViewVisibility(DOT_IDS[i], if (i < dots) View.VISIBLE else View.GONE)
        }
    }

    private data class RowIds(
        val times: Int,
        val start: Int,
        val end: Int,
        val bar: Int,
        val info: Int,
        val title: Int,
        val sub: Int,
    )
}

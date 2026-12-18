package com.hezhi.assistant.learning

import com.hezhi.assistant.data.TodoTask

/**
 * 本地演示数据：当没有真实学习通账号时，用来验证登录态之外的完整交互链路。
 * 所有任务均标记为 demo，UI 会明确提示「本地演示数据」，不会冒充真实服务端状态。
 */
object DemoLearning {
    fun seed(): List<TodoTask> = listOf(
        TodoTask(
            id = "demo-hw-1",
            type = "作业",
            title = "实验报告：计算机网络基础",
            course = "计算机网络基础",
            dueText = "今天 23:59",
            status = "未提交",
            detail = "本地演示任务：点击「标记完成」模拟服务端状态变为已完成。",
            source = "demo",
        ),
        TodoTask(
            id = "demo-hw-2",
            type = "作业",
            title = "第 3 章课后练习",
            course = "高等数学",
            dueText = "明天 18:00",
            status = "未提交",
            detail = "本地演示任务。",
            source = "demo",
        ),
        TodoTask(
            id = "demo-exam-1",
            type = "考试",
            title = "期中考试（大学英语）",
            course = "大学英语",
            dueText = "12月28日 09:00",
            status = "待考试",
            detail = "本地演示任务：考试安排示例。",
            source = "demo",
        ),
        TodoTask(
            id = "demo-checkin-1",
            type = "签到",
            title = "课堂签到：数字媒体技术",
            course = "数字媒体技术",
            dueText = "进行中",
            status = "待签到",
            detail = "本地演示任务：真实模式下签到入口会跳转学习通官方页面由用户本人完成。",
            source = "demo",
        ),
        TodoTask(
            id = "demo-notice-1",
            type = "通知",
            title = "实训室临时调整通知",
            course = "计算机应用基础",
            dueText = "12月16日",
            status = "待查看",
            detail = "本地演示任务：通知类待办示例。",
            source = "demo",
        ),
    )
}

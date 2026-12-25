package com.hezhi.assistant.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.hezhi.assistant.MainActivity

/** 小组件点击：直接回到合职助手课程表页。 */
object WidgetClicks {
    private const val RC_OPEN_APP = 1001
    private val FLAGS = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

    fun openApp(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            RC_OPEN_APP,
            Intent(context, MainActivity::class.java)
                .setAction(Intent.ACTION_MAIN)
                .putExtra(MainActivity.EXTRA_OPEN_TAB, 0)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            FLAGS,
        )

    /** 二维码支付：进入生活页并直接打开一卡通付款码。 */
    fun openCampusCard(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            RC_CAMPUS_CARD,
            Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_OPEN_TAB, 3)
                .putExtra(MainActivity.EXTRA_QUICK_ACTION, "campus_card")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            FLAGS,
        )

    /** 洗衣机扫码：进入生活页后由 App 打开原生洗衣机页。 */
    fun openLaundry(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            RC_LAUNDRY,
            Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_OPEN_TAB, 3)
                .putExtra(MainActivity.EXTRA_QUICK_ACTION, "laundry")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            FLAGS,
        )

    /** 取件码：进入取件页查看包裹与取件码。 */
    fun openPickup(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            RC_PICKUP,
            Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_OPEN_TAB, 2)
                .putExtra(MainActivity.EXTRA_QUICK_ACTION, "pickup")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            FLAGS,
        )

    /** 身份码：进入取件页后由 App 打开快递平台中心的身份码页。 */
    fun openIdentityCode(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            RC_IDENTITY,
            Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_OPEN_TAB, 2)
                .putExtra(MainActivity.EXTRA_QUICK_ACTION, "identity_code")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            FLAGS,
        )

    private const val RC_CAMPUS_CARD = 1002
    private const val RC_LAUNDRY = 1003
    private const val RC_IDENTITY = 1004
    private const val RC_PICKUP = 1005
}

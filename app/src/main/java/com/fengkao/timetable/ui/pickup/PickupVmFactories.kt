package com.fengkao.timetable.ui.pickup

import android.content.Context
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.fengkao.timetable.data.pickup.PickupGraph

/**
 * ViewModel 工厂（替代原来的 Hilt 注入）。
 *
 * 依赖都来自 [PickupGraph] 的单例，工厂只负责把构造参数传进去。
 */
object PickupVmFactories {

    fun main(): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            IdCodeViewModel(
                PickupGraph.registry,
                PickupGraph.session,
                PickupGraph.appContextOrNull() ?: error("PickupGraph 未初始化"),
            )
        }
    }

    fun express(): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            ExpressViewModel(
                PickupGraph.registry,
                PickupGraph.session,
                PickupGraph.appContextOrNull() ?: error("PickupGraph 未初始化"),
            )
        }
    }

    fun mine(): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            PickupAccountViewModel(
                PickupGraph.registry,
                PickupGraph.session,
                PickupGraph.pddQrClient,
                PickupGraph.appContextOrNull() ?: error("PickupGraph 未初始化"),
            )
        }
    }
}

/**
 * 取件主页条码卡片和「快递平台中心」的身份码共用同一个 ViewModel：
 * 避免主页与身份码页各自刷新一次，触发拼多多接口限频；选中平台也保持同步。
 */
object PickupIdCode {
    @Volatile
    private var instance: IdCodeViewModel? = null

    fun get(context: Context): IdCodeViewModel {
        instance?.let { return it }
        return synchronized(this) {
            instance ?: IdCodeViewModel(
                PickupGraph.registry,
                PickupGraph.session,
                context.applicationContext,
            ).also { instance = it }
        }
    }
}

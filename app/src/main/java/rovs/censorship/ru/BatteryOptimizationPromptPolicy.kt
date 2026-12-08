package rovs.censorship.ru

internal fun shouldRequestBatteryOptimizationExemption(
    promptHandled: Boolean,
    alreadyExempt: Boolean,
): Boolean = !promptHandled && !alreadyExempt

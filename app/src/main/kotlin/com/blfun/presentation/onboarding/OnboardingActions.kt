package com.blfun.ui

import com.blfun.feature.onboarding.application.*

internal class OnboardingActions(private val controller: OnboardingStateHolder, private val onAccept: () -> Unit) {
    fun setAccepted(value: Boolean) = controller.setAccepted(value)
    fun openTerms() = controller.openTerms()
    fun dismissTerms() = controller.dismissTerms()
    fun complete() { if (controller.acknowledge()) onAccept() }
}

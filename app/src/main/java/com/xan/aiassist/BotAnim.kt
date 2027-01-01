package com.xan.aiassist

import com.airbnb.lottie.LottieAnimationView

object BotAnim {
    fun idle(v: LottieAnimationView) {
        v.setAnimation(R.raw.bot_idle)
        v.playAnimation()
    }
    fun listening(v: LottieAnimationView) {
        v.setAnimation(R.raw.bot_listening)
        v.playAnimation()
    }
    fun speaking(v: LottieAnimationView) {
        v.setAnimation(R.raw.bot_speaking)
        v.playAnimation()
    }
}

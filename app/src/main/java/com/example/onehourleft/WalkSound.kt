package com.example.onehourleft

/**
 * 캐릭터가 걸을 때 나는 발소리. 걷는 동안 계속 반복하고, 멈추면 끈다.
 * 조이스틱을 끝까지 밀어 빨리 뛸 때는 빠른 발소리(generic_foot_sound_faster)로 바뀐다.
 * 장면을 떠날 때는 [stop]을 불러 준다.
 */
object WalkSound {
    private var current: SfxPlayer.Prepared? = null
    private var currentFast = false

    /** 매 프레임 불러도 된다. [moving]이면 걷는 소리, [fast]면 빠른 소리로 이어서 낸다. */
    fun update(moving: Boolean, fast: Boolean) {
        if (!moving) { stop(); return }
        if (current?.isActive() == true && currentFast == fast) return
        current?.stop()
        current = SfxPlayer.play(
            if (fast) R.raw.generic_foot_sound_faster else R.raw.generic_foot_sound,
            loop = true,
            volume = VOLUME,
        )
        currentFast = fast
    }

    fun stop() {
        current?.stop()
        current = null
    }

    /** 조이스틱을 이만큼(0~1) 넘게 밀면 뛰는 것으로 본다. */
    const val RUN_THRESHOLD = 0.75f
    private const val VOLUME = 0.8f
}

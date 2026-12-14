package dev.pekt.engine

/**
 * PE 334 — Spilling the Beans（倾倒豆子）
 *
 * 一维 chip-firing：总数 T、一阶矩 S1、二阶矩 S2=Σi²a_i 守恒（每次操作 S2 += 2）。
 * 对本题连续且各碗 ≥2 的初始配置，终局是长度 T+1 的连续区间去掉一个洞 H：
 *   H = (T+1)L + T(T+1)/2 − S1，
 * 取使 L ≤ H ≤ L+T 的 L，则 S2_final = Σ_{k=0}^{T}(L+k)² − H²，
 * 答案 = (S2_final − S2_initial)/2。
 * 最终答案：150320021261690835。
 */
internal fun solve0334Impl(): Long {
    val n = 1500
    val b = IntArray(n)
    var t = 123456L
    for (i in 0 until n) {
        t = if (t % 2L == 0L) t / 2 else (t / 2) xor 926252L
        b[i] = (t % 2048).toInt() + 1
    }
    var total = 0L
    var s1 = 0L
    var s2 = 0L
    for (i in 0 until n) {
        val v = b[i].toLong()
        total += v
        s1 += i * v
        s2 += i.toLong() * i * v
    }
    val c = total * (total + 1) / 2
    var l = Math.floorDiv(s1 - c, total)
    fun hole(lv: Long) = (total + 1) * lv + c - s1
    var h = hole(l)
    if (h < l) { l += 1; h = hole(l) } else if (h > l + total) { l -= 1; h = hole(l) }
    require(h in l..(l + total)) { "hole is outside the final block" }
    val s2Final = (total + 1) * l * l + 2 * l * c + total * (total + 1) * (2 * total + 1) / 6 - h * h
    return (s2Final - s2) / 2
}

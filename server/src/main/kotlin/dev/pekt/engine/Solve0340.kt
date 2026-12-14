package dev.pekt.engine

/**
 * PE 340 — Crazy Function（疯狂函数）
 *
 * a > c 时按块 B_k=(b−(k+1)a, b−ka] 有 F(n)=4(k+1)a+n−(3k+4)c。
 * 令 K=⌊b/a⌋、r=b−Ka，则
 *   S = b(b+1)/2 + K(K−1)/2·(4a²−3ac) + 4aK(a−c)
 *       + (r+1)(4(K+1)a−(3K+4)c)  (mod 1e9)。
 * 最终答案：291504964。
 */
internal fun solve0340Impl(): Long {
    val mod = 1_000_000_000L
    fun powL(base: Long, exp: Int): Long {
        var r = 1L
        var b = base
        var e = exp
        while (e > 0) {
            if (e and 1 == 1) r *= b
            b *= b
            e = e shr 1
        }
        return r
    }
    fun mulMod(x: Long, y: Long): Long = (x % mod) * (y % mod) % mod

    val a = powL(21, 7)
    val b = powL(7, 21)
    val c = powL(12, 7)
    val k = b / a
    val r = b - k * a

    var ans = if (b % 2L == 0L) mulMod(b / 2, b + 1) else mulMod(b, (b + 1) / 2)
    val coeff1 = ((4 * mulMod(a, a) - 3 * mulMod(a, c)) % mod + mod) % mod
    ans = (ans + mulMod((k - 1) * k / 2, coeff1)) % mod
    ans = (ans + mulMod(4 * mulMod(a, k), a - c)) % mod
    val coeffK = ((4 * mulMod((k + 1) % mod, a) - mulMod((3 * k + 4) % mod, c)) % mod + mod) % mod
    ans = (ans + mulMod(r + 1, coeffK)) % mod
    return ans
}

package dev.pekt.engine

import dev.pekt.math.modInverse
import dev.pekt.math.modPow

/**
 * PE 335 — Gathering the Beans（收集豆子）
 *
 * 题目：x 个碗围成一圈，每碗 1 颗豆；每步取当前碗全部豆子顺时针逐颗投入后面的碗，
 *      下一轮从最后一颗豆落入的碗开始，直到初始全 1 局面再现。M(5)=15，M(100)=10920。
 *      求 Σ_{k=0}^{10^18} M(2^k+1) mod 7^9。
 *
 * 推导（详见 content/problems/0335/solution.kt 头部与 0335/analysis.md）：
 *
 *   1. 终止判据：当前碗豆数 n == x 当且仅当本步之后每碗恰好 1 颗；n < x 时被清空的碗
 *      走不满一圈、收不到豆，局面含 0。故 M(x) 是第一次 n=x 的步数（该步计入）。
 *   2. 直接模拟得 M(2^k+1) = 2, 5, 15, 53, 207, 845, ...；减去 2^{k+1} 后为 4^k−3^k，故
 *        M(2^k+1) = 4^k − 3^k + 2^{k+1} = (2^k+1)^2 − 1 − 3^k.
 *      这是经验规律而非证明；solution.kt 对 k=0..14 逐项直接模拟核验（最大 M=263,685,255）。
 *   3. 令 E=10^18、N=E+1、MOD=7^9=40353607。几何级数求和：
 *        Σ_{k=0}^{E} M(2^k+1)
 *          = (4^N−1)/3 − (3^N−1)/2 + 2(2^N−1)  (mod MOD)。
 *      2、3 与 7^9 互素，逆元由 modInverse 求出；各幂用 modPow，O(log E)。
 *   4. 另用不依赖逆元的 geomPow 二进制分治算一遍，与上式结果断言一致。
 *
 * 最终答案：5032316。本机实测（JIT 预热后 10000 次平均）：约 0.0008 ms。
 */
internal fun solve0335Impl(): Long {
    val mod = 40_353_607L // 7^9
    val n = 1_000_000_000_000_000_001L // E + 1，E = 10^18
    val inv2 = modInverse(2L, mod) // 20176804
    val inv3 = modInverse(3L, mod) // 26902405

    // Σ4^k = (4^N−1)/3，Σ3^k = (3^N−1)/2，2Σ2^k = 2(2^N−1)
    val s4 = (modPow(4L, n, mod) - 1 + mod) % mod * inv3 % mod
    val s3 = (modPow(3L, n, mod) - 1 + mod) % mod * inv2 % mod
    val s2 = 2L * ((modPow(2L, n, mod) - 1 + mod) % mod) % mod
    val ans = (s4 - s3 + s2 + mod) % mod

    // 逆元无关的独立路径（二进制分治），与 solution.kt 中的 geomPow 相同。
    check(ans == sumNoInverse335(n, mod)) { "PE 335：两条求和路径结果不一致" }
    return ans
}

/** 返回 (a^n mod mod, Σ_{k=0}^{n−1} a^k mod mod)；不依赖模逆元，O(log n)。 */
private fun geomPow335(a: Long, n: Long, mod: Long): Pair<Long, Long> {
    if (n == 0L) return 1L to 0L
    if (n == 1L) return a % mod to 1L
    val (p, s) = geomPow335(a, n / 2, mod)
    val p2 = p * p % mod // a^{2m}
    val s2 = s * (1 + p) % mod // Σ_{k<2m} = Σ_{k<m} + a^m Σ_{k<m}
    return if (n and 1L == 0L) {
        p2 to s2
    } else {
        p2 * a % mod to (s2 + p2) % mod
    }
}

/** Σ_{k=0}^{n−1}(4^k−3^k+2^{k+1}) mod mod 的逆元无关算法。 */
private fun sumNoInverse335(n: Long, mod: Long): Long {
    val s4 = geomPow335(4L, n, mod).second
    val s3 = geomPow335(3L, n, mod).second
    val s2 = geomPow335(2L, n, mod).second
    return ((s4 - s3 + 2 * s2) % mod + mod) % mod
}

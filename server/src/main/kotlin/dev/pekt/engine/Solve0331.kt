package dev.pekt.engine

import java.util.stream.IntStream

/**
 * PE 331 — Cross Flips（十字翻转）
 *
 * 题目：N×N 棋盘，黑格 C_N={(x,y): (N-1)² ≤ x²+y² < N²}。每步翻整行+整列 2N-1 格，
 *      T(N) 为清空的最少步数（无解记 0）。已知 T(5)=3,T(10)=29,T(1000)=395253，
 *      求 Σ_{i=3}^{31} T(2^i-i)。
 *
 * 推导（详见 content/problems/0331/solution.kt 头部与 0331/analysis.md）：
 *   1. GF(2)：x_{r,c}=B_{r,c}⊕R_r⊕C_c，R/C 为按键矩阵的行/列异或。
 *   2. N 偶：唯一解 x=B⊕p_r⊕p_c（p=行黑格数奇偶，C_N 对称故 p=行=列）。
 *      T=2k(N-k)+P-4S，k=#{p_y=1}，P=黑格总数，S=#{黑格 {x,y}: p_x≠p_y}。
 *   3. N 奇：可解 iff 所有行/列奇偶性相同。i 奇且 i≥5 时 N=2^i-i 的第 0 行 1 格（奇）、
 *      第 N-1 行 ⌊√(2N-2)⌋+1=2^{(i+1)/2} 格（偶）⇒ 无解；仅 i=3 的 N=5 贡献 T=3
 *      （GF(2) 解空间 2^8=256 个解枚举最小权重 3）。
 *   4. 行 y 的黑格是连续区间 [b+1,a]：a=⌊√(N²-1-y²)⌋, b=⌊√((N-1)²-1-y²)⌋（负→-1）。
 *      a,b 单调不增，用两个指针摊销 O(N) 扫出 P,k；位集存 p[0..⌊√((N²-1)/2)⌋]，
 *      对 x<y 的区间按 64 位字 popcount 得 S。两阶段并行（阶段 1 写互不相交的 64 位字，
 *      阶段 2 只扫 y≥~N/√2 的尾部）。
 *
 * 验证：GF(2) 高斯消元 N=5 rank=17/25（零空间 8 维，最小权重 3）、N=10/N=12 唯一解
 *      权重 29/31、N=27 不一致；题面 T(5)=3,T(10)=29,T(1000)=395253；i=4..14 的 O(N²)
 *      逐格构造与 O(N) 行区间法逐一相等。
 * 复杂度：O(ΣN) 时间（ΣN≈1.43×10⁹ 行，8 线程），O(N/√2) 位位集（i=30 时约 95 MB）。
 * 最终答案：467178235146843549。本机实测（8 线程 JIT 预热后 3 轮最快）：约 2706 ms。
 */
internal fun solve0331Impl(): Long = totalSum331()

private fun isqrt331(x: Long): Long {
    if (x <= 0L) return 0L
    var r = Math.sqrt(x.toDouble()).toLong()
    while ((r + 1) * (r + 1) <= x) r++
    while (r * r > x) r--
    return r
}

/* ------------------------------------------------------------------ 偶数 N 的 O(N) 主算法 */

private fun solveEven331(N: Long): Long {
    require(N > 0L && (N and 1L) == 0L)
    val n2m1 = N * N - 1
    val m2m1 = (N - 1) * (N - 1) - 1

    // 只有 x<y 的黑色格会被查询；这类 x 满足 x² < N²/2，位集只需存到 xLimit。
    val xLimit = isqrt331((N * N - 1) / 2)
    val bits = LongArray(((xLimit ushr 6) + 1).toInt())

    val par = Runtime.getRuntime().availableProcessors()
    val chunks = par * 4
    var chunk = (((N + chunks - 1) / chunks) + 63L) and (-64L)
    if (chunk <= 0L) chunk = 64L
    val CH = chunk
    val nch = ((N + CH - 1) / CH).toInt()

    // ---- 阶段 1：每 64 行为一块互不重叠的字，算 P、k 并写 p 位集 ----
    val pArr = LongArray(nch)
    val kArr = LongArray(nch)
    IntStream.range(0, nch).parallel().forEach { ci ->
        val y0 = ci * CH
        val y1 = if (y0 + CH < N) y0 + CH else N
        var a = isqrt331(n2m1 - y0 * y0)
        var b = if (m2m1 - y0 * y0 >= 0L) isqrt331(m2m1 - y0 * y0) else -1L
        var a2 = a * a
        var b2 = if (b >= 0L) b * b else 1L
        var y2 = y0 * y0
        var p = 0L
        var k = 0L
        var y = y0
        while (y < y1) {
            val limOut = n2m1 - y2
            while (a2 > limOut) { a2 -= 2 * a - 1; a-- }
            val limIn = m2m1 - y2
            while (b >= 0L && b2 > limIn) { b2 -= 2 * b - 1; b-- }
            val cnt = a - b
            p += cnt
            if ((cnt and 1L) != 0L) {
                k++
                if (y <= xLimit) {
                    val wi = (y ushr 6).toInt()
                    bits[wi] = bits[wi] or (1L shl (y and 63L).toInt())
                }
            }
            y2 += 2 * y + 1
            y++
        }
        pArr[ci] = p
        kArr[ci] = k
    }
    var P = 0L
    var k = 0L
    for (i in 0 until nch) { P += pArr[i]; k += kArr[i] }

    // ---- 阶段 2：只扫 x<y 区间非空的行。条件 lo=b+1 ≤ y-1 即 b ≤ y-2，二分找起点 ----
    var loY = 0L
    var hiY = N - 1
    while (loY < hiY) {
        val mid = (loY + hiY) ushr 1
        val arg = m2m1 - mid * mid
        val bb = if (arg >= 0L) isqrt331(arg) else -1L
        if (bb <= mid - 2) hiY = mid else loY = mid + 1
    }
    val yStart = loY and (-64L)
    val nch2 = ((N - yStart + CH - 1) / CH).toInt()
    val sArr = LongArray(nch2)
    IntStream.range(0, nch2).parallel().forEach { ci ->
        val y0 = yStart + ci * CH
        val y1 = if (y0 + CH < N) y0 + CH else N
        var a = isqrt331(n2m1 - y0 * y0)
        var b = if (m2m1 - y0 * y0 >= 0L) isqrt331(m2m1 - y0 * y0) else -1L
        var a2 = a * a
        var b2 = if (b >= 0L) b * b else 1L
        var y2 = y0 * y0
        var s = 0L
        var y = y0
        while (y < y1) {
            val limOut = n2m1 - y2
            while (a2 > limOut) { a2 -= 2 * a - 1; a-- }
            val limIn = m2m1 - y2
            while (b >= 0L && b2 > limIn) { b2 -= 2 * b - 1; b-- }
            val cnt = a - b
            val pp = (cnt and 1L).toInt()
            val lo = b + 1
            val r0 = if (a < y - 1) a else y - 1
            if (r0 >= lo) {
                val l = lo.toInt()
                val r = r0.toInt()
                val wl = l ushr 6
                val wr = r ushr 6
                var ones: Long
                if (wl == wr) {
                    val len = r - l + 1
                    val mask = (if (len == 64) -1L else (1L shl len) - 1L) shl (l and 63)
                    ones = java.lang.Long.bitCount(bits[wl] and mask).toLong()
                } else {
                    ones = java.lang.Long.bitCount(bits[wl] and (-1L shl (l and 63))).toLong()
                    val rb = r and 63
                    ones += java.lang.Long.bitCount(
                        bits[wr] and (if (rb == 63) -1L else (1L shl (rb + 1)) - 1L)
                    ).toLong()
                    var w = wl + 1
                    while (w < wr) { ones += java.lang.Long.bitCount(bits[w]).toLong(); w++ }
                }
                val len = r0 - lo + 1
                s += if (pp != 0) len - ones else ones
            }
            y2 += 2 * y + 1
            y++
        }
        sArr[ci] = s
    }
    var S = 0L
    for (i in 0 until nch2) S += sArr[i]

    return 2 * k * (N - k) + P - 4 * S
}

/* ------------------------------------------------------------------ 奇数小棋盘：N=5 穷举 */

private fun oddN5Brute331(): Long {
    val n = 5
    val b = Array(n) { BooleanArray(n) }
    for (r in 0 until n) for (c in 0 until n) {
        val d = r * r + c * c
        b[r][c] = d >= (n - 1) * (n - 1) && d < n * n
    }
    val rp = IntArray(n) { r -> (0 until n).count { c -> b[r][c] } and 1 }
    val cp = IntArray(n) { c -> (0 until n).count { r -> b[r][c] } and 1 }
    if (rp.toSet().size != 1 || cp.toSet().size != 1) return 0L
    val P = (0 until n).sumOf { r -> (0 until n).count { c -> b[r][c] } } and 1
    var best = Int.MAX_VALUE
    for (rm in 0 until (1 shl n)) {
        if ((Integer.bitCount(rm) and 1) != P) continue
        for (cm in 0 until (1 shl n)) {
            if ((Integer.bitCount(cm) and 1) != P) continue
            var w = 0
            for (r in 0 until n) for (c in 0 until n) {
                val x = (if (b[r][c]) 1 else 0) xor ((rm shr r) and 1) xor ((cm shr c) and 1)
                w += x
            }
            if (w < best) best = w
        }
    }
    return best.toLong()
}

/* ------------------------------------------------------------------ 奇数列的不可解性 O(1) 校验 */

/** 对奇数 i≥5，N=2^i-i 的第 0 行有 1 格（奇），第 N-1 行有 ⌊√(2N-2)⌋+1=2^{(i+1)/2} 格（偶）。 */
private fun assertOddUnsolvable331(i: Int): Boolean {
    val N = (1L shl i) - i
    val row0 = 1L
    val lastRow = isqrt331(2 * N - 2) + 1
    return (row0 and 1L) != (lastRow and 1L)
}

/* ------------------------------------------------------------------ 总和 */

/** 奇数 i≥5 的不可解性校验（O(1)/项）。 */
private fun oddChecks331() {
    var i = 5
    while (i <= 31) {
        check(assertOddUnsolvable331(i)) { "odd i=$i 应不可解" }
        i += 2
    }
}

/** 14 个偶数项（i=4,6,...,30）的 T 值。 */
private fun evenTerms331(): LongArray {
    val terms = LongArray(14)
    var i = 4
    var idx = 0
    while (i <= 30) {
        terms[idx++] = solveEven331((1L shl i) - i)
        i += 2
    }
    return terms
}

private fun totalSum331(): Long {
    oddChecks331()
    return oddN5Brute331() + evenTerms331().sum()
}

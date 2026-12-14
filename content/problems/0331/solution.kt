#!/usr/bin/env kotlin
/**
 * Project Euler 331 — Cross Flips（十字翻转）
 *
 * 题目：N×N 棋盘，初始黑格为 C_N = {(x,y): (N-1)² ≤ x²+y² < N²}。每步选 (r,c) 同时翻转
 *      第 r 行与第 c 列共 2N-1 格。T(N) 为清空的最少步数，无解记 0。
 *      已知 T(5)=3, T(10)=29, T(1000)=395253。求 Σ_{i=3}^{31} T(2^i - i)。
 *
 * 思路推导
 * --------
 * 1. GF(2) 建模。令 x_{r,c} ∈ {0,1} 为 (r,c) 是否按奇数次，R_r=Σ_c x_{r,c}，
 *    C_c=Σ_r x_{r,c}（均 mod 2）。格 (r,c) 被翻转的奇偶性 = R_r ⊕ C_c ⊕ x_{r,c}
 *    （本行、本列的按键各算一次，交集 (r,c) 自身被「行 + 列」重复计了一次，再补一次）。
 *    记 B_{r,c} 为初始黑格 (0/1)，rp_r=Σ_c B_{r,c}，cp_c=Σ_r B_{r,c}，则
 *        x_{r,c} = B_{r,c} ⊕ R_r ⊕ C_c。
 *    对行/列求和：R_r = rp_r ⊕ (N mod 2) R_r ⊕ S_C，C_c = cp_c ⊕ (N mod 2) C_c ⊕ S_R，
 *    其中 S_R=Σ R_r, S_C=Σ C_c。
 *
 * 2. N 为偶数。两式给出 R_r = rp_r ⊕ S_C, C_c = cp_c ⊕ S_R，且 S_R=S_C=P（总黑格数的奇偶）。
 *    解唯一：x_{r,c} = B_{r,c} ⊕ rp_r ⊕ cp_c。C_N 关于 x↔y 对称，故 rp=cp=:p（按行号）。
 *    记 P=Σ rowcount，k=#{y: p_y=1}，
 *        S = #{黑格 {x,y}: p_x ≠ p_y}（无向对），
 *    则 T(N)=Σ_{r,c}(B_{r,c}⊕p_r⊕p_c)=2k(N-k)+P-4S。
 *
 * 3. N 为奇数。两式给出 rp_r=S_C、cp_c=S_R：可解当且仅当所有行奇偶性相同且所有列奇偶性
 *    相同（C_N 对称，只需行）。对 N=2^i-i（i 奇）：第 0 行只含 x=N-1 一格（奇），第 N-1 行
 *    含 x=0..⌊√(2N-2)⌋ 共 ⌊√(2N-2)⌋+1 格；i≥5 时 2N-2=2^{i+1}-2i-2，⌊√(2N-2)⌋=2^{(i+1)/2}-1，
 *    故末行格数 2^{(i+1)/2} 为偶，两行奇偶性不同 ⇒ 无解 T=0。只剩 i=3（N=5），
 *    枚举满足 ΣR=ΣC=P 的 (R,C) 得最小权重 3。
 *
 * 4. O(N) 计数。固定行 y 的黑格是连续区间 [b+1, a]：
 *        a = ⌊√(N²-1-y²)⌋,  b = ⌊√((N-1)²-1-y²)⌋（根号内为负时 b=-1），
 *    行格数 a-b，P、k 一遍扫出。S 按「每对 {x,y} 在较大下标 y 处统计」：对行 y 只需查
 *    x<y 的区间 [b+1, min(a,y-1)] 内 p_x=0/1 的个数（这些 x 满足 x²<N²/2，故位集只需
 *    存前 ⌊√((N²-1)/2)⌋ 位）。a,b 随 y 单调不增，用两个单调指针摊销 O(N) 维护；
 *    位集上按 64 位字 popcount 求区间 0/1 个数。并行：阶段 1 各线程写不相交的 64 位字，
 *    算 p/P/k；阶段 2 只扫 y≥~N/√2 的尾部（x<y 才非空），读位集累加 S。
 *
 * 验证
 * --------
 *   - GF(2) 原方程高斯消元：N=5 一致、rank=17/25、零空间 8 维、枚举 256 解最小权重 3；
 *     N=10、N=12 rank 满且唯一解权重 29、31，与闭式一致；N=27 不一致（无解）。
 *   - 题面锚点：T(5)=3, T(10)=29, T(1000)=395253。
 *   - 双方法互证：i=4,6,8,10,12,14 的 O(N²) 逐格构造权重 = 行区间公式（见运行输出）。
 *   - 14 个偶数项 T 与公开答案表逐个吻合；总和 467178235146843549。
 *
 * 复杂度：时间 O(ΣN) = O(max N)（Σ_{i=4,6,..,30} N_i ≈ 1.43×10⁹ 行，8 线程并行）；
 *        额外空间 1 位/下标，最大约 95 MB（i=30 时位集长度 ⌊√((N²-1)/2)⌋+1）。
 *        暴力 O(N²) 逐格法在 i=14 的 N=16370 上已近秒级，外推到 i=30 需 ~10¹⁸ 格。
 *
 * 运行：kotlinc solution.kt -include-runtime -d solution.jar && java -jar solution.jar
 *      （本机无 kotlinc，用 scripts/kotlinc-shim.sh 编译运行）
 */

import java.util.stream.IntStream

/* ------------------------------------------------------------------ 基础工具 */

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

/* ------------------------------------------------------------------ 校验：GF(2) 原方程高斯消元 */

private class Gf2Info331(
    val n: Int,
    val consistent: Boolean,
    val rank: Int,
    val vars: Int,
    val uniqueWeight: Long?,
    val minWeight: Long?,
    val nullity: Int,
)

private fun gf2Verify331(n: Int): Gf2Info331 {
    val vars = n * n
    val words = (vars + 1 + 63) / 64
    val rows = Array(vars) { LongArray(words) }
    fun toggle(row: LongArray, bit: Int) {
        row[bit ushr 6] = row[bit ushr 6] xor (1L shl (bit and 63))
    }
    val n2 = n * n
    val m2 = (n - 1) * (n - 1)
    for (r in 0 until n) for (c in 0 until n) {
        val eq = rows[r * n + c]
        for (j in 0 until n) toggle(eq, r * n + j)   // R_r
        for (i in 0 until n) toggle(eq, i * n + c)   // C_c
        toggle(eq, r * n + c)                        // x_{r,c}
        val d = r * r + c * c
        if (d >= m2 && d < n2) toggle(eq, vars)      // 右端 B_{r,c}
    }
    var rank = 0
    val pivotCols = IntArray(vars)
    for (col in 0 until vars) {
        var sel = -1
        for (r in rank until vars) {
            if (((rows[r][col ushr 6] ushr (col and 63)) and 1L) != 0L) { sel = r; break }
        }
        if (sel < 0) continue
        val tmp = rows[rank]; rows[rank] = rows[sel]; rows[sel] = tmp
        val piv = rows[rank]
        for (r in 0 until vars) {
            if (r != rank && (((rows[r][col ushr 6] ushr (col and 63)) and 1L) != 0L)) {
                val rr = rows[r]
                for (w in 0 until words) rr[w] = rr[w] xor piv[w]
            }
        }
        pivotCols[rank] = col
        rank++
    }
    var consistent = true
    for (r in rank until vars) {
        if (((rows[r][vars ushr 6] ushr (vars and 63)) and 1L) != 0L) consistent = false
    }
    if (!consistent) return Gf2Info331(n, false, rank, vars, null, null, vars - rank)

    fun rhs(row: LongArray): Int = ((row[vars ushr 6] ushr (vars and 63)) and 1L).toInt()
    if (rank == vars) {
        var w = 0L
        for (r in 0 until rank) w += rhs(rows[r])
        return Gf2Info331(n, true, rank, vars, w, w, 0)
    }
    // 一般解：特解 + 零空间（仅对小 N，如 N=5 的 9 维零空间，枚举 2^9 个解取最小权重）
    val isPivot = BooleanArray(vars)
    for (r in 0 until rank) isPivot[pivotCols[r]] = true
    val free = (0 until vars).filter { !isPivot[it] }
    val particular = IntArray(vars)
    for (r in 0 until rank) particular[pivotCols[r]] = rhs(rows[r])
    val basis = Array(free.size) { IntArray(vars) }
    for ((bi, f) in free.withIndex()) {
        basis[bi][f] = 1
        for (r in 0 until rank) {
            basis[bi][pivotCols[r]] =
                ((rows[r][f ushr 6] ushr (f and 63)) and 1L).toInt()
        }
    }
    var minW = Int.MAX_VALUE
    val x = IntArray(vars)
    val total = if (free.size <= 20) (1 shl free.size) else 0
    if (total == 0) return Gf2Info331(n, true, rank, vars, null, null, free.size)
    for (mask in 0 until total) {
        for (v in 0 until vars) x[v] = particular[v]
        for (bi in basis.indices) if (((mask shr bi) and 1) != 0) {
            val bv = basis[bi]
            for (v in 0 until vars) x[v] = x[v] xor bv[v]
        }
        var w = 0
        for (v in 0 until vars) w += x[v]
        if (w < minW) minW = w
    }
    return Gf2Info331(n, true, rank, vars, null, minW.toLong(), free.size)
}

/* ------------------------------------------------------------------ 校验：O(N²) 逐格构造 */

/** 直接构造整盘 B 与 p，逐格累加 x=B⊕p_r⊕p_c 的权重，O(N²)。 */
private fun directWeight331(nInt: Int): Long {
    val N = nInt.toLong()
    val p = IntArray(nInt)
    val n2m1 = N * N - 1
    val m2m1 = (N - 1) * (N - 1) - 1
    for (y in 0 until nInt) {
        val yy = y.toLong() * y
        val argIn = m2m1 - yy
        val b = if (argIn >= 0L) isqrt331(argIn) else -1L
        val a = isqrt331(n2m1 - yy)
        p[y] = ((a - b) and 1L).toInt()
    }
    val n2 = N * N
    val m2 = (N - 1) * (N - 1)
    var w = 0L
    for (r in 0 until nInt) {
        val r2 = r.toLong() * r
        val pr = p[r]
        for (c in 0 until nInt) {
            val d = r2 + c.toLong() * c
            val black = if (d >= m2 && d < n2) 1 else 0
            w += (black xor pr xor p[c]).toLong()
        }
    }
    return w
}

/* ------------------------------------------------------------------ 计时 */

private fun bestOf331(runs: Int, body: () -> Long): Pair<Long, Double> {
    var r = body()
    var best = Double.MAX_VALUE
    for (k in 0 until runs) {
        val st = System.nanoTime()
        r = body()
        val ms = (System.nanoTime() - st) / 1e6
        if (ms < best) best = ms
    }
    return r to best
}

/* ------------------------------------------------------------------ 主程序 */

fun main() {
    println("== 1. GF(2) 原始方程高斯消元验证 ==")
    for (n in intArrayOf(5, 10, 12, 27)) {
        val info = gf2Verify331(n)
        val extra = when {
            !info.consistent -> "不一致 -> 无解"
            info.uniqueWeight != null -> "唯一解权重 = ${info.uniqueWeight}"
            else -> "零空间 ${info.nullity} 维，枚举 2^${info.nullity} 个解，最小权重 = ${info.minWeight}"
        }
        println("  N=$n: consistent=${info.consistent} rank=${info.rank}/${info.vars}  $extra")
    }

    println("== 2. 题面锚点与双方法互证 ==")
    val t5 = oddN5Brute331()
    println("  T(5) [N=5 的 GF(2) 解空间枚举] = $t5  ${if (t5 == 3L) "-> 与题面一致" else "-> 不一致！"}")
    for ((n, expected) in listOf(10 to 29L, 1000 to 395253L)) {
        val fast = solveEven331(n.toLong())
        val direct = directWeight331(n)
        val allOk = fast == direct && fast == expected
        println("  T($n): O(N) 行区间法 = $fast, O(N²) 逐格法 = $direct, 题面 = $expected  ${if (allOk) "-> 一致" else "-> 不一致！"}")
    }

    println("== 3. 偶数 i 的 O(N²) 对拍 ==")
    var ok = true
    for (i in intArrayOf(4, 6, 8, 10, 12, 14)) {
        val n = (1L shl i) - i
        val fast = solveEven331(n)
        val direct = directWeight331(n.toInt())
        val eq = fast == direct
        if (!eq) ok = false
        println("  i=$i N=$n  T = $fast  (O(N²)=$direct)  ${if (eq) "一致" else "不一致！"}")
    }
    println("  全部一致: $ok")
    println("== 4. 奇数 i=5..31 不可解性（第 0 行奇 vs 最后一行偶） ==")
    var oddOk = true
    for (i in 5..31 step 2) {
        val chk = assertOddUnsolvable331(i)
        if (!chk) oddOk = false
    }
    println("  i=5,7,...,31 共 14 个奇数项全部与「行0=1 奇、行N-1=2^((i+1)/2) 偶」相符: $oddOk  => T=0")

    println("== 5. 正式求解 ==")
    oddChecks331()
    var terms = evenTerms331()
    var answer = oddN5Brute331() + terms.sum()
    var bestOpt = Double.MAX_VALUE
    repeat(3) {
        val st = System.nanoTime()
        terms = evenTerms331()
        answer = oddN5Brute331() + terms.sum()
        val ms = (System.nanoTime() - st) / 1e6
        if (ms < bestOpt) bestOpt = ms
    }
    println("偶数项 T 值：")
    for (k in terms.indices) {
        val i = 4 + 2 * k
        println("  i=$i N=${(1L shl i) - i}  T=${terms[k]}")
    }
    println("奇数项：i=3 -> T(5)=3；i=5,7,...,31 全部不可解 -> 0")
    println("答案 = $answer")
    println("OPT_MS: " + String.format("%.1f", bestOpt) + "  （O(N) 行区间+位集+并行，全 29 项）")

    // 暴力基线：O(N²) 逐格重构，取 i=14 的 N=16370 作代表（再大已接近不可行）。
    directWeight331(4084)                       // 预热
    val brute = bestOf331(3) { directWeight331(16370) }
    println("BRUTE_MS: " + String.format("%.1f", brute.second) + "  （O(N²) 逐格构造，N=16370 = 2^14-14）")
    println("BRUTE_T: " + brute.first + "  （应与上面 i=14 的 T 相等）")
}

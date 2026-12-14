#!/usr/bin/env kotlin
/**
 * Project Euler 339 — Peredur Fab Efrawg（佩雷杜尔之子）
 *
 * 题目：初始有 n 只白羊、n 只黑羊（总数 m = 2n，黑羊数 b = n）。每一步从全部 m 只羊中
 *      等概率选一只叫：若黑羊叫，一只白羊过河变黑（b+1）；若白羊叫，一只黑羊过河变白
 *      （b−1）。每次变色之后，Peredur 可以移走任意多只白羊（减小 m、保持 b），使最终
 *      黑羊数的期望最大。记最优期望为 E(n)。已知 E(5) ≈ 6.871346，求 E(10000)（六位小数）。
 *
 * 思路推导
 * --------
 * 记 V(m, b) 为「当前共有 m 只、其中 b 只黑，轮到 Peredur 决定移走多少只白羊」时的最优
 * 期望终值。移走白羊就是把总数缩到 m' ∈ [b, m]；随后一次叫声里黑羊叫的概率是 b/m'、
 * 白羊叫的概率是 (m'−b)/m'，于是 Bellman 方程是
 *
 *     V(m, 0) = 0,   V(m, m) = m,
 *     V(m, b) = max_{b ≤ m' ≤ m} [ (b/m') V(m', b+1) + ((m'−b)/m') V(m', b−1) ],
 *
 * 其中 m' = b（白羊全部移光，立刻以 b 只黑羊结束）这一项取值 b。
 * 初始（第一次叫声之前不能移羊）：
 *
 *     E(n) = (1/2) V(2n, n+1) + (1/2) V(2n, n−1).
 *
 * 最优结构（Bellman 方程对 m 归纳可证，下面第 2 节用全状态值迭代逐项核验）：
 *   （a）b ≤ m/2 时，白羊是「负资产」，V(m, b) 与 m 无关，等于 A[b] := V(2b−1, b)；
 *   （b）b > m/2 时，不再移羊最优，V(m, ·) 在 [⌊m/2⌋, m] 上满足调和方程
 *        b·D_{b+1} = (m−b)·D_b，  D_b := V(m,b) − V(m,b−1)
 *        ⇒ D_b = D_1 · C(m−1, b−1)，边界 V(m,⌊m/2⌋)=A[⌊m/2⌋]、V(m,m)=m。
 *
 * 令 p_b = C(2b−2, b−1) / 4^{b−1}（p_1 = 1，p_b = p_{b−1}·(2b−3)/(2b−2)），把 b 取到
 * 2b−1 的调和段求和（Σ_{j=b−1}^{2b−2} C(2b−2, j) = 2^{2b−3}(1+p_b)）得到闭式递推
 *
 *     r_b = 2 p_b / (1 + p_b),
 *     A[1] = 1,   A[b] = A[b−1] + (2b−1 − A[b−1]) · r_b        (b ≥ 2).
 *
 * 最后 V(2n, n−1) = A[n−1]；由 Σ_{j=n}^{2n−1} C(2n−1, j) = 2^{2n−2} 得
 *
 *     V(2n, n+1) = A[n] + (2n − A[n]) · ((2n−1)/n) · p_n,
 *     E(n) = ½ · [ V(2n, n+1) + A[n−1] ].
 *
 * 验证
 * ----
 * 1. 题面参照：闭式递推给出 E(5) = 6.871346330582335…，六位小数 6.871346，与题面一致。
 * 2. 全状态 Bellman 值迭代（不预设「最优停止边界」）：对 m ≤ 400 的全部 (m,b) 状态，
 *    每轮穷举全部移羊数 m' 做 Bellman 值迭代，得到 E(n) (n ≤ 200)，与闭式递推逐项比对；
 *    同时核验结构（a）V(m,b)=A[b]（b ≤ m/2）、单调性与（b）b > m/2 的调和残差。
 * 3. 精度与舍入：用 60 位 BigDecimal 与 Double 各跑一遍 n = 10000；两者差值约 4e-12，
 *    而结果距六位小数的舍入边界仍有 2.9e-7，舍入稳定。
 *
 * 复杂度
 * ------
 * 闭式递推 O(n) 次 BigDecimal 运算（每步 1 次除法）；n = 10000 只需 10000 步。
 * 暴力 Bellman 值迭代 O(N^4) 级（N = 40 时约 1 千万次状态更新），只用于小规模核验。
 * 实测毫秒数见 main 的计时节（JIT 预热后取多轮最优）。
 *
 * 运行
 * ----
 * OUTDIR=/tmp/kc-339 bash scripts/kotlinc-shim.sh content/problems/0339/solution.kt
 * java -cp /tmp/kc-339:<kotlin-stdlib-2.1.21.jar> SolutionKt
 */

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

private const val N_FINAL = 10_000
private const val BF_N = 200         // Bellman 暴力验证的最大 n（状态总数 m ≤ 2·BF_N = 400）
private const val PREC = 60          // 闭式递推的 BigDecimal 精度（十进制有效位）

// ═══════════════════════ 1. 闭式递推（正式路径） ═══════════════════════

/** 用 BigDecimal 按 A[b] 闭式递推求 E(n)，返回 60 位精度的未舍入值。 */
private fun eClosedBig(n: Int, mc: MathContext): BigDecimal {
    val two = BigDecimal(2)
    var p = BigDecimal.ONE          // p_1 = 1
    var aPrev = BigDecimal.ZERO     // A[0] = 0
    var a = BigDecimal.ONE          // A[1] = 1
    for (b in 2..n) {
        // p_b = p_{b−1} · (2b−3)/(2b−2)
        p = p.multiply(BigDecimal(2 * b - 3)).divide(BigDecimal(2 * b - 2), mc)
        // r_b = 2p_b/(1+p_b);  A[b] = A[b−1] + (2b−1 − A[b−1])·r_b
        val r = two.multiply(p).divide(BigDecimal.ONE.add(p), mc)
        val next = a.add(BigDecimal(2 * b - 1).subtract(a).multiply(r, mc), mc)
        aPrev = a
        a = next
    }
    // V(2n, n+1) = A[n] + (2n − A[n])·((2n−1)/n)·p_n
    val vUp = a.add(
        BigDecimal(2 * n).subtract(a)
            .multiply(BigDecimal(2 * n - 1))
            .multiply(p)
            .divide(BigDecimal(n), mc),
        mc,
    )
    return vUp.add(aPrev).divide(two, mc)
}

/** 同一递推的 Double 版本（用于和 BigDecimal 比精度、核验 n 较小时的误差）。 */
private fun eClosedDouble(n: Int): Double {
    var p = 1.0
    var aPrev = 0.0
    var a = 1.0
    for (b in 2..n) {
        p *= (2.0 * b - 3) / (2.0 * b - 2)
        val r = 2.0 * p / (1.0 + p)
        val next = a + (2.0 * b - 1 - a) * r
        aPrev = a
        a = next
    }
    val vUp = a + (2.0 * n - a) * (2.0 * n - 1) / n * p
    return 0.5 * (vUp + aPrev)
}

/** 闭式递推的 A[b] 表（Double），供 Bellman 暴力对照结构用。 */
private fun aTable(n: Int): DoubleArray {
    val a = DoubleArray(n + 1)
    var p = 1.0
    a[1] = 1.0
    for (b in 2..n) {
        p *= (2.0 * b - 3) / (2.0 * b - 2)
        val r = 2.0 * p / (1.0 + p)
        a[b] = a[b - 1] + (2.0 * b - 1 - a[b - 1]) * r
    }
    return a
}

// ═══════════════════════ 2. Bellman 全状态暴力（只用于核验） ═══════════════════════

/**
 * 对 m = 1..2N 的全部 (m,b) 状态做 Bellman 值迭代，不预设「最优停止边界」。
 *
 * 固定 m 时，m' < m 的候选值已由更小的 m 行算出，记作 C_m(b)；
 * m' = m 的候选值恰是调和项 H_m(b) = (b/m)V(m,b+1) + ((m−b)/m)V(m,b−1)。
 * 于是 V(m,b) = max(C_m(b), H_m(b))。从 V = C 出发做 Gauss–Seidel 迭代
 * （只增不减），收敛到最小的超调和优函数，即 Bellman 方程的最小不动点（最优值）。
 * 返回的 V[m][b] 为 Double。
 */
private fun bellmanBrute(nMax: Int): Array<DoubleArray> {
    val M = 2 * nMax
    val v = Array(M + 1) { DoubleArray(it + 1) }
    for (m in 1..M) {
        val row = v[m]
        row[m] = m.toDouble()
        // C_m(b)：移走至少一只白羊（m' < m）或直接移光白羊（m' = b，值 b）的最优值
        val c = DoubleArray(m)
        for (b in 1 until m) {
            var best = b.toDouble()                       // m' = b：移光白羊，立即以 b 结束
            for (mp in b + 1 until m) {
                val val2 = (b.toDouble() / mp) * v[mp][b + 1] +
                    ((mp - b).toDouble() / mp) * v[mp][b - 1]
                if (val2 > best) best = val2
            }
            c[b] = best
            row[b] = best
        }
        // Gauss–Seidel：V(b) ← max(V(b), 调和项)，从下方单调收敛
        var iter = 0
        while (true) {
            var diff = 0.0
            val bd = m.toDouble()
            for (b in 1 until m) {
                val h = (b / bd) * row[b + 1] + ((m - b) / bd) * row[b - 1]
                if (h > row[b]) {
                    diff = maxOf(diff, h - row[b])
                    row[b] = h
                }
            }
            iter++
            if (diff < 1e-13 || iter > 5_000_000) break
        }
    }
    return v
}

private fun eBrute(v: Array<DoubleArray>, n: Int): Double =
    0.5 * (v[2 * n][n + 1] + v[2 * n][n - 1])

private fun fmt(x: Double, digits: Int): String = String.format(java.util.Locale.US, "%.${digits}f", x)

fun main() {
    val mc = MathContext(PREC, RoundingMode.HALF_EVEN)

    println("== 1. 闭式递推：小 n 与题面参照 ==")
    for (n in 1..6) {
        println("  E($n) = " + eClosedBig(n, mc).setScale(12, RoundingMode.HALF_UP).toPlainString())
    }
    val e5 = eClosedBig(5, mc).setScale(6, RoundingMode.HALF_UP).toPlainString()
    println("  E(5) 六位小数 = $e5  -> 题面 6.871346  " + (if (e5 == "6.871346") "✓" else "✗"))

    println("== 2. Bellman 全状态值迭代暴力对照（m ≤ ${2 * BF_N}，不预设最优停止边界）==")
    val tBruteFirst = System.nanoTime()
    val v = bellmanBrute(BF_N)
    val bruteFirstMs = (System.nanoTime() - tBruteFirst) / 1e6
    var maxErrE = 0.0
    var maxErrA = 0.0
    var maxHarm = 0.0
    var maxMonoViol = 0.0
    var maxMajorityRemovalGain = Double.NEGATIVE_INFINITY
    val aTab = aTable(2 * BF_N)
    for (n in 1..BF_N) {
        maxErrE = maxOf(maxErrE, Math.abs(eBrute(v, n) - eClosedDouble(n)))
    }
    for (m in 2..2 * BF_N) {
        for (b in 1..m / 2) maxErrA = maxOf(maxErrA, Math.abs(v[m][b] - aTab[b]))
        for (b in m / 2 + 1 until m) {
            val h = (b.toDouble() / m) * v[m][b + 1] + ((m - b).toDouble() / m) * v[m][b - 1]
            maxHarm = maxOf(maxHarm, Math.abs(v[m][b] - h))
        }
    }
    // 结构 (a) 的单调性：b 固定时 V(m,b) 在 m ∈ [b, 2b−1] 上应不减（之后恒为 A[b]）。
    for (b in 1..BF_N) {
        for (m in b until 2 * b - 1) {
            maxMonoViol = maxOf(maxMonoViol, v[m][b] - v[m + 1][b])
        }
    }
    // 结构 (b) 的「不移最优」：b > m/2 时，任何 m' < m 的移羊候选都不应超过 V(m,b)。
    for (m in 2..2 * BF_N) {
        for (b in m / 2 + 1 until m) {
            var best = b.toDouble()
            for (mp in b + 1 until m) {
                val cand = (b.toDouble() / mp) * v[mp][b + 1] +
                    ((mp - b).toDouble() / mp) * v[mp][b - 1]
                if (cand > best) best = cand
            }
            maxMajorityRemovalGain = maxOf(maxMajorityRemovalGain, best - v[m][b])
        }
    }
    println("  max_{n ≤ $BF_N} |E_brute(n) − E_closed(n)| = " + String.format(java.util.Locale.US, "%.3e", maxErrE))
    println("  结构 (a) b ≤ m/2：max |V(m,b) − A[b]|        = " + String.format(java.util.Locale.US, "%.3e", maxErrA))
    println("  结构 (a) 单调性：max [V(m,b) − V(m+1,b)]_+   = " + String.format(java.util.Locale.US, "%.3e", maxMonoViol))
    println("  结构 (b) b > m/2：max |V − 调和项|（含边界）   = " + String.format(java.util.Locale.US, "%.3e", maxHarm))
    println("  结构 (b) 移羊候选超出不移的最大值            = " + String.format(java.util.Locale.US, "%.3e", maxMajorityRemovalGain))
    for (n in intArrayOf(1, 2, 3, 4, 5, BF_N)) {
        println("  n=$n  E_brute=" + fmt(eBrute(v, n), 12) + "  E_closed=" + fmt(eClosedDouble(n), 12))
    }
    println("  Bellman 暴力首轮（含 JIT 冷启动）耗时 = " + fmt(bruteFirstMs, 1) + " ms")

    println("== 3. 精度与舍入（n = $N_FINAL）==")
    val eBig = eClosedBig(N_FINAL, mc)
    val eDbl = eClosedDouble(N_FINAL)
    println("  BigDecimal(${PREC} 位) = " + eBig.setScale(24, RoundingMode.HALF_UP).toPlainString())
    println("  Double                  = " + fmt(eDbl, 15))
    println("  |BigDecimal − Double|   = " + String.format(java.util.Locale.US, "%.3e", Math.abs(eBig.toDouble() - eDbl)))
    val scaled = eBig.movePointRight(6)
    val frac = scaled.subtract(scaled.setScale(0, RoundingMode.FLOOR))
    // 距上/下舍入边界（小数部分 = 0.5）的间距，以 1e-6 为单位
    val marginDown = frac.subtract(BigDecimal("0.5")).abs()
    val answerBig = eBig.setScale(6, RoundingMode.HALF_UP).toPlainString()
    println("  ×10^6 的小数部分 = " + frac.setScale(12, RoundingMode.HALF_UP).toPlainString() +
        "；距 0.5 边界 " + marginDown.setScale(9, RoundingMode.HALF_UP).toPlainString() + "（×10^−6 单位）")
    println("  Double 舍入 = " + fmt(eDbl, 6) + "  BigDecimal 舍入 = " + answerBig +
        "  " + (if (fmt(eDbl, 6) == answerBig) "✓ 一致" else "✗ 不一致"))

    println("== 4. 计时（JIT 预热后，取多轮最优）==")
    // 预热
    repeat(2) { bellmanBrute(10); eClosedBig(N_FINAL, mc); eClosedDouble(N_FINAL) }
    var bestBrute = Double.MAX_VALUE
    repeat(3) {
        val t0 = System.nanoTime()
        bellmanBrute(BF_N)
        bestBrute = minOf(bestBrute, (System.nanoTime() - t0) / 1e6)
    }
    var bestOpt = Double.MAX_VALUE
    repeat(5) {
        val t0 = System.nanoTime()
        eClosedBig(N_FINAL, mc)
        bestOpt = minOf(bestOpt, (System.nanoTime() - t0) / 1e6)
    }
    var bestDbl = Double.MAX_VALUE
    repeat(5) {
        val t0 = System.nanoTime()
        eClosedDouble(N_FINAL)
        bestDbl = minOf(bestDbl, (System.nanoTime() - t0) / 1e6)
    }
    println("BRUTE_MS: " + fmt(bestBrute, 3) + "   (Bellman 全状态值迭代，m ≤ ${2 * BF_N}，N=$BF_N，best-of-3)")
    println("OPT_MS: " + fmt(bestOpt, 3) + "   (闭式递推 BigDecimal(${PREC} 位)，n = $N_FINAL，best-of-5)")
    println("DOUBLE_MS: " + fmt(bestDbl, 4) + "   (同一递推的 Double 版，n = $N_FINAL，best-of-5)")

    println("ANSWER: $answerBig")
}

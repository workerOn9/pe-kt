#!/usr/bin/env kotlin
/**
 * Project Euler 334 — Spilling the Beans（倾倒豆子）
 *
 * 题目：无限直线上有 1500 个相邻的碗，初始豆数 b_i 由递推生成。一次操作从某个碗取出 2 颗豆，
 *      左右相邻的碗各放 1 颗；直到所有碗都只有 0 或 1 颗。求操作总次数。
 *
 * 思路推导
 * --------
 * 1. 阿贝尔性：稳定化的最终局面与操作顺序无关。
 * 2. 二阶矩势能：定义 S2 = Σ i² a_i。在位置 i 操作一次使 S2 改变
 *      (i−1)² + (i+1)² − 2i² = 2，
 *    故总步数 = (S2_final − S2_initial) / 2。
 * 3. 总数 T = Σ a_i 与一阶矩 S1 = Σ i·a_i 均守恒。
 * 4. 形状引理：对本题初始 1500 个碗「连续且每碗 ≥ 2」的配置，最终稳定局面必为
 *    长度 T+1 的连续区间去掉恰好一个位置（空位可在端点，退化为长度 T 的全 1 区间）。
 *    因此终局由 [L, L+T] \ {H} 描述，其中
 *      H = (T+1)·L + T(T+1)/2 − S1，
 *    取使 L ≤ H ≤ L+T 的整数 L 即可（一次 floor 除 + 必要时 ±1）。
 * 5. 代回 S2_final = Σ_{k=0}^{T}(L+k)² − H²，答案 = (S2_final − S2_initial)/2。
 *
 * 验证
 * ----
 * - 题给数列前两项：289、145；
 * - 直接稳定化模拟 [289,145] 得 3419100（题面样例），与闭式、二阶矩结果一致；
 * - 多组小规模「连续且 ≥2」配置直接模拟，终局均为「长度 T+1 去一个洞」且步数一致。
 *
 * 复杂度：O(n) 生成 + O(n) 求矩 + O(1) 闭式；暴力逐次稳定化与总步数同阶。
 *
 * 运行：kotlinc solution.kt -include-runtime -d solution.jar && java -jar solution.jar
 *      （本机无 kotlinc，用 scripts/kotlinc-shim.sh 编译运行）
 */

import java.util.ArrayDeque

private fun generateB(n: Int): IntArray {
    val b = IntArray(n)
    var t = 123456L
    for (i in 0 until n) {
        t = if (t % 2L == 0L) t / 2 else (t / 2) xor 926252L
        b[i] = (t % 2048).toInt() + 1
    }
    return b
}

/** 直接按定义稳定化（批量 topple：每次把当前碗的 floor(h/2) 对一起处理），返回总步数与裁剪后的终局。 */
private fun stabilizeDirect(initial: IntArray): Pair<Long, List<Int>> {
    val total = initial.sum().toLong()
    val margin = total.toInt() + 5
    val h = IntArray(initial.size + 2 * margin)
    for (i in initial.indices) h[margin + i] = initial[i]
    val q = ArrayDeque<Int>()
    val inQ = BooleanArray(h.size)
    for (i in h.indices) if (h[i] >= 2) { q.add(i); inQ[i] = true }
    var moves = 0L
    while (q.isNotEmpty()) {
        val i = q.removeFirst()
        inQ[i] = false
        val cur = h[i]
        if (cur < 2) continue
        val t = cur / 2
        h[i] = cur - 2 * t
        moves += t
        h[i - 1] += t
        h[i + 1] += t
        if (h[i - 1] >= 2 && !inQ[i - 1]) { inQ[i - 1] = true; q.add(i - 1) }
        if (h[i + 1] >= 2 && !inQ[i + 1]) { inQ[i + 1] = true; q.add(i + 1) }
    }
    var l = 0
    while (h[l] == 0) l++
    var r = h.size
    while (h[r - 1] == 0) r--
    return moves to h.copyOfRange(l, r).toList()
}

/** 形状引理 + 二阶矩闭式。 */
private fun solveByFormula(b: IntArray): Long {
    var total = 0L
    var s1 = 0L
    var s2 = 0L
    for (i in b.indices) {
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
    require(h in l..(l + total)) { "hole $h not in block [$l, ${l + total}]" }
    val s2Final = (total + 1) * l * l + 2 * l * c + total * (total + 1) * (2 * total + 1) / 6 - h * h
    return (s2Final - s2) / 2
}

/** 校验：终局必须是 [L, L+T] 去掉一个 H 的形式（可能 H 在端点）。 */
private fun isBlockMinusHole(h: List<Int>, total: Int): Boolean {
    if (h.any { it > 1 }) return false
    if (h.count { it == 1 } != total) return false
    return h.size <= total + 1
}

fun main() {
    val b1500 = generateB(1500)
    println("b1=${b1500[0]} b2=${b1500[1]}  (题面 289, 145)")

    // 题面样例：两个碗分别 289 与 145 颗，直接模拟
    val sample = intArrayOf(289, 145)
    val (directMoves, sampleFinal) = stabilizeDirect(sample)
    val formulaMoves = solveByFormula(sample)
    println("样例 [289,145] 直接模拟=$directMoves  闭式=$formulaMoves  " +
        (if (directMoves == 3419100L && directMoves == formulaMoves) "-> 与题面 3419100 一致" else "-> 不一致！"))
    println("  样例终局长度=${sampleFinal.size}, 1 的个数=${sampleFinal.count { it == 1 }}, 形状引理=${isBlockMinusHole(sampleFinal, 434)}")

    // 小规模随机形状验证
    val rng = java.util.Random(20261214L)
    var randomOk = 0
    repeat(120) {
        val n = 1 + rng.nextInt(5)
        val a = IntArray(n) { 2 + rng.nextInt(6) }
        val total = a.sum()
        val (mv, fin) = stabilizeDirect(a)
        val ok = isBlockMinusHole(fin, total) && mv == solveByFormula(a)
        if (ok) randomOk++ else println("  FAIL $a -> $mv vs ${solveByFormula(a)} final=$fin")
    }
    println("小规模随机全 ≥2 配置：$randomOk / 120 通过形状+步数一致")

    // 正式求解
    val t0 = System.nanoTime()
    val answer = solveByFormula(b1500)
    val optMs = (System.nanoTime() - t0) / 1e6
    println("== 正式求解 ==")
    println("答案 = $answer")
    println("OPT_MS: " + String.format("%.3f", optMs) + "  （O(n) 闭式）")

    // 暴力基线：题面两碗样例的直接稳定化（JIT 预热后取 3 次最快）
    var bruteBest = Double.MAX_VALUE
    for (round in 0 until 4) {
        val s = System.nanoTime()
        val (m, _) = stabilizeDirect(sample)
        val ms = (System.nanoTime() - s) / 1e6
        require(m == 3419100L)
        if (round > 0 && ms < bruteBest) bruteBest = ms
    }
    println("BRUTE_MS: " + String.format("%.3f", bruteBest) + "  （[289,145] 直接稳定化，3 轮最快）")
}

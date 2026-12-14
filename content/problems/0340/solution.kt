#!/usr/bin/env kotlin
/**
 * Project Euler 340 — Crazy Function（疯狂函数）
 *
 * 题目：F(n)=n−c (n>b)，否则 F(n)=F(a+F(a+F(a+F(a+n))))；S(a,b,c)=Σ_{n=0}^{b}F(n)。
 *      已知 a=50,b=2000,c=40 时 F(0)=3240, F(2000)=2040, S=5204240。
 *      求 S(21^7, 7^21, 12^7) 的最后 9 位。
 *
 * 思路推导
 * --------
 * 设 a>c（本题 21^7 > 12^7）。把 n 按
 *   B_k = (b−(k+1)a, b−ka]      (k = 0,1,2,…)
 * 分块。B_0 中 a+n>b，连续展开 4 次得 F(n)=4a+n−4c。
 * 归纳：若 B_{k−1} 上 F(m)=4ka+m−(3k+1)c，则对 n∈B_k 有 a+n∈B_{k−1}，
 *   F(a+n) = (4k+1)a+n−(3k+1)c，
 * 又因 a>c 可验证后续参数均 >b，再展开三次 F 每次减 c 并在中间加 a，得
 *   F(n) = 4(k+1)a + n − (3k+4)c      (n∈B_k).
 *
 * 令 K=⌊b/a⌋，r=b−Ka。前 K 个完整块各长 a，第 K 块只取 n=0..r（共 r+1 项）。
 *   S = b(b+1)/2
 *     + (K(K−1)/2)(4a²−3ac) + 4aK(a−c)
 *     + (r+1)(4(K+1)a−(3K+4)c).
 * 只需对 10^9 取模（各种乘积用模乘，避免 Long 溢出）。
 *
 * 验证
 * ----
 * - 题面样例 S(50,2000,40)=5204240；并逐个核对 F(0)=3240、F(2000)=2040；
 * - 用直接递归（带记忆化）在小参数上逐 n 对照块公式（见 solution.kt 的 checkBlockFormula）。
 *
 * 复杂度：O(log b)（幂运算）+ O(1) 公式。
 *
 * 运行：kotlinc solution.kt -include-runtime -d solution.jar && java -jar solution.jar
 *      （本机无 kotlinc，用 scripts/kotlinc-shim.sh 编译运行）
 */

private const val MOD = 1_000_000_000L

private fun powL(base: Long, exp: Int): Long {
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

private fun mulMod(a: Long, b: Long): Long = (a % MOD) * (b % MOD) % MOD

private fun triMod(n: Long): Long =
    if (n % 2L == 0L) mulMod(n / 2, n + 1) else mulMod(n, (n + 1) / 2)

/** 用闭式求 S(a,b,c) mod 1e9，要求 c ≤ a。 */
private fun sumMod(a: Long, b: Long, c: Long): Long {
    val k = b / a
    val r = b - k * a
    var ans = triMod(b)

    // 完整块 k'=0..K-1：Σ a(4(k'+1)a − (3k'+4)c)
    val coeff1 = ((4 * mulMod(a, a) - 3 * mulMod(a, c)) % MOD + MOD) % MOD
    val p = (k - 1) * k / 2
    ans = (ans + mulMod(p, coeff1)) % MOD
    ans = (ans + mulMod(4 * mulMod(a, k), a - c)) % MOD

    // 第 K 块（长度 r+1）
    val coeffK = ((4 * mulMod((k + 1) % MOD, a) - mulMod((3 * k + 4) % MOD, c)) % MOD + MOD) % MOD
    ans = (ans + mulMod(r + 1, coeffK)) % MOD
    return ans
}

/** 直接按定义递归求 F(n)，带记忆化（只用于小参数验证）。 */
private fun makeF(a: Long, b: Long, c: Long): (Long) -> Long {
    val memo = HashMap<Long, Long>()
    fun f(n: Long): Long {
        if (n > b) return n - c
        memo[n]?.let { return it }
        var u = a + n
        repeat(3) { u = a + f(u) }
        val res = f(u)
        memo[n] = res
        return res
    }
    return ::f
}

fun main() {
    println("== 题面样例 a=50,b=2000,c=40 ==")
    val f = makeF(50, 2000, 40)
    println("F(0)=${f(0)}  (题面 3240)")
    println("F(2000)=${f(2000)}  (题面 2040)")
    println("S=${sumMod(50, 2000, 40)}  (题面 5204240)")

    // 块公式验证：对小参数逐 n 比较
    var checked = 0
    var mismatches = 0
    for ((aa, bb, cc) in listOf(Triple(50L, 2000L, 40L), Triple(17L, 300L, 5L), Triple(29L, 500L, 11L))) {
        val ff = makeF(aa, bb, cc)
        var sumDirect = 0L
        for (n in 0..bb) sumDirect += ff(n)
        if (sumDirect != sumMod(aa, bb, cc)) mismatches++
        checked++
    }
    println("小参数 ΣF 直接递归 vs 闭式：$checked 组，失配 $mismatches")

    val a = powL(21, 7)
    val b = powL(7, 21)
    val c = powL(12, 7)
    println("a=$a b=$b c=$c")
    val t0 = System.nanoTime()
    val ans = sumMod(a, b, c)
    val optMs = (System.nanoTime() - t0) / 1e6
    println("== 正式求解 ==")
    println("最后 9 位 = $ans")
    println("OPT_MS: " + String.format("%.3f", optMs))

    // 暴力基线：小参数逐 n 递归（50,2000,40）
    var bruteBest = Double.MAX_VALUE
    for (round in 0 until 5) {
        val s = System.nanoTime()
        val ff = makeF(50, 2000, 40)
        var sm = 0L
        for (n in 0L..2000L) sm += ff(n)
        val ms = (System.nanoTime() - s) / 1e6
        require(sm == 5204240L)
        if (round > 0 && ms < bruteBest) bruteBest = ms
    }
    println("BRUTE_MS: " + String.format("%.3f", bruteBest) + "  （(50,2000,40) 逐 n 记忆化递归）")
}

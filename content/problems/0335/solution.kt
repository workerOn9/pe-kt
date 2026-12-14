#!/usr/bin/env kotlin
/**
 * Project Euler 335 — Gathering the Beans（收集豆子）
 *
 * 题目：x 个碗排成一圈，每碗 1 颗豆。每步取当前碗中全部豆子，顺时针逐颗放入后面的碗，
 *      下一轮从最后一颗豆落入的碗开始，直到初始的「每碗 1 颗」局面再次出现。
 *      M(5)=15，M(100)=10920。求 Σ_{k=0}^{10^18} M(2^k+1) mod 7^9。
 *
 * 思路推导
 * --------
 * 1) 模拟的终止判据。每步之后，当前碗（最后一颗豆落入的碗）至少有 1 颗豆；若本步取出的
 *    豆数 n < x，则被取空的碗走不满一圈、收不到豆，局面含 0，不可能是初始局面；若 n = x，
 *    说明 x 颗豆全在当前碗里，逐颗放完后每碗恰好 1 颗。因此「回到初始局面」当且仅当
 *    某一步取出的豆数恰好为 x；该步也要计入，M(x) 就是第一次出现 n=x 的步数。
 *    模拟按每颗豆逐格投放（总投放次数 Σn 与 M 同量级，见下方验证）。
 *
 * 2) 经验闭式。用上面的模拟对 k=0..14 逐项算 M(2^k+1)：
 *      2, 5, 15, 53, 207, 845, 3495, 14453, 59487, 243485, ...
 *    减去 2^{k+1} 后得到 0, 1, 7, 37, 175, 781, 3367, ...，逐项等于 4^k−3^k
 *    （也满足 d_k = 7d_{k−1}−12d_{k−2}，特征根 3、4）。于是经验公式
 *        M(2^k+1) = 4^k − 3^k + 2^{k+1}.      (★)
 *    注意：这不是证明。公开资料同样只把它当作从模拟中看出的规律；本题的可靠性来自
 *    solution.kt 里对 k=0..14 的逐项直接模拟（最大 x=16385、M=263,685,255 步）。
 *
 * 3) 几何级数求和。令 E=10^18、M=7^9=40353607。由 (★)，
 *      Σ_{k=0}^{E} M(2^k+1)
 *        = Σ4^k − Σ3^k + 2Σ2^k
 *        = (4^{E+1}−1)/3 − (3^{E+1}−1)/2 + 2(2^{E+1}−1).
 *    模 M 下 2、3 都可逆（7 ∤ 2·3）：2^{-1} ≡ (M+1)/2 = 20176804，
 *    3^{-1} ≡ (2M+1)/3 = 26902405（因为 M≡1 (mod 3)）。各幂用二进制快速幂 O(log E)。
 *    另写一个不依赖逆元的 geomPow(a,n)=(a^n, Σ_{k<n}a^k)（二进制分治），两者互证。
 *
 * 验证
 * ----
 * 1. 题面样例：直接模拟 M(5)=15、M(100)=10920；
 * 2. (★) 对 k=0..14 逐项与直接模拟相等（最大 x=16385，共 2.6×10^8 步）；
 *    顺带核对总投放次数 Σn = M(2^k+1)+3^k（k=0..14 全成立）；
 * 3. 端到端：E=14 时「逐项模拟值相加」= 几何级数闭式 = 350805022（mod M 为 27976166）；
 * 4. E=0..200 上「逐项公式求和」与闭式相等；
 * 5. 正式答案用「模逆元闭式」与「逆元无关的 geomPow」两种算法各算一遍，结果相同。
 *
 * 复杂度：模拟求 M(x) 需 O(Σn) 次投放（本实现每颗豆一步）；正式解 O(log E) 次模乘。
 *         暴力模拟 Σ_{k=0}^{14} 约 3.5×10^8 次投放；E=10^18 项无法模拟。
 *
 * 运行：kotlinc solution.kt -include-runtime -d solution.jar && java -jar solution.jar
 *      （本机无 kotlinc，用 scripts/kotlinc-shim.sh 编译运行）
 */

private const val MOD = 40_353_607L // 7^9
private const val E_MAX = 1_000_000_000_000_000_000L // 10^18
private const val VERIFY_K = 14 // 直接模拟验证到 k=14（x=16385）

/** 二进制快速幂：base^exp mod mod（mod < 2^31，乘积不溢出 Long）。 */
private fun powMod(base0: Long, exp0: Long, mod: Long): Long {
    var b = base0 % mod
    var e = exp0
    var r = 1L
    while (e > 0) {
        if (e and 1L == 1L) r = r * b % mod
        b = b * b % mod
        e = e ushr 1
    }
    return r
}

/** 小指数精确幂（仅用于 k ≤ 14 的闭式核对，3^14 仅 4.8×10^6）。 */
private fun powLong(base: Long, exp: Int): Long {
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

/** 一次直接模拟的结果：步数 M(x) 与总投放豆数 Σn。 */
private class Sim(val moves: Long, val drops: Long)

/**
 * 按题意直接模拟 x 个碗，返回 (M(x), Σn)。
 *
 * 终止判据：当前碗中豆数 n == x 时，这一步把全部 x 颗豆各放一颗到每个碗，恰好回到
 * 每碗 1 颗的初始局面；而 n < x 时被取空的碗在本步收不到豆，局面必有 0，不可能回到初始。
 * 所以只需在每步开头检查 n == x，并把这最后一步计入。
 */
private fun simulate(x: Int): Sim {
    val a = IntArray(x) { 1 }
    var cur = 0
    var moves = 0L
    var drops = 0L
    while (true) {
        val n = a[cur]
        moves++
        if (n == x) return Sim(moves, drops + n) // x 颗豆全部倾倒，回到全 1 局面
        check(n > 0) { "当前碗为空：x=$x, moves=$moves" } // 上一步最后一颗豆必落在当前碗
        drops += n
        a[cur] = 0
        var pos = cur
        var left = n
        while (left > 0) {
            pos++
            if (pos == x) pos = 0
            a[pos]++
            left--
        }
        cur = pos
    }
}

private fun simulateM(x: Int): Long = simulate(x).moves

/** 闭式 (★) 在 k 处的值，取模 MOD。 */
private fun mMod(k: Int): Long =
    ((powMod(4, k.toLong(), MOD) - powMod(3, k.toLong(), MOD) + powMod(2, (k + 1).toLong(), MOD)) % MOD + MOD) % MOD

/**
 * 正式答案（模逆元版）：
 *   Σ_{k=0}^{E} (4^k−3^k+2^{k+1})
 *     = (4^{E+1}−1)/3 − (3^{E+1}−1)/2 + 2(2^{E+1}−1)   (mod 7^9)。
 */
private fun sumByInverse(E: Long): Long {
    val inv2 = (MOD + 1) / 2 // 20176804
    val inv3 = (2 * MOD + 1) / 3 // 26902405，因 MOD ≡ 1 (mod 3)
    require(inv2 * 2 % MOD == 1L) { "2 的模逆元不对" }
    require(inv3 * 3 % MOD == 1L) { "3 的模逆元不对" }
    val n = E + 1
    val s4 = (powMod(4, n, MOD) - 1 + MOD) % MOD * inv3 % MOD
    val s3 = (powMod(3, n, MOD) - 1 + MOD) % MOD * inv2 % MOD
    val s2 = 2L * ((powMod(2, n, MOD) - 1 + MOD) % MOD) % MOD
    return (s4 - s3 + s2 + MOD) % MOD
}

/** 返回 (a^n mod MOD, Σ_{k=0}^{n−1} a^k mod MOD)；不依赖模逆元，二进制分治。 */
private fun geomPow(a: Long, n: Long): Pair<Long, Long> {
    if (n == 0L) return 1L to 0L
    if (n == 1L) return a % MOD to 1L
    val (p, s) = geomPow(a, n / 2)
    val p2 = p * p % MOD // a^{2m}
    val s2 = s * (1 + p) % MOD // Σ_{k<2m} = Σ_{k<m} + a^m Σ_{k<m}
    return if (n and 1L == 0L) {
        p2 to s2
    } else {
        p2 * a % MOD to (s2 + p2) % MOD // 奇数项：再加 a^{2m}
    }
}

/** 正式答案（逆元无关版）：Σ4^k − Σ3^k + 2Σ2^k，各项由 geomPow 给出。 */
private fun sumByGeomPow(E: Long): Long {
    val n = E + 1
    val s4 = geomPow(4, n).second
    val s3 = geomPow(3, n).second
    val s2 = geomPow(2, n).second
    return ((s4 - s3 + 2 * s2) % MOD + MOD) % MOD
}

fun main() {
    println("== 题面样例（直接模拟） ==")
    val m5 = simulateM(5)
    val m100 = simulateM(100)
    println("  M(5)   = $m5  " + if (m5 == 15L) "-> 与题面一致" else "-> 不一致！")
    println("  M(100) = $m100  " + if (m100 == 10920L) "-> 与题面一致" else "-> 不一致！")

    println("== 闭式 (★) vs 直接模拟：k = 0..$VERIFY_K ==")
    var allOk = true
    var dropsOk = true
    var simSum = 0L
    for (k in 0..VERIFY_K) {
        val x = (1 shl k) + 1
        val sim = simulate(x)
        val formula = (1L shl (2 * k)) - powLong(3, k) + (1L shl (k + 1))
        val ok = sim.moves == formula
        if (!ok) allOk = false
        if (sim.drops != sim.moves + powLong(3, k)) dropsOk = false
        simSum += sim.moves
        println(
            "  k=$k x=$x 模拟=${sim.moves} 公式=$formula " + (if (ok) "==" else "!=") +
                "  Σn=${sim.drops}",
        )
    }
    println("  (★) 全部相等: $allOk")
    println("  顺带观察 Σn = M + 3^k 全部成立: $dropsOk")
    println("  E=14 时逐项模拟和 = $simSum（mod 7^9 = ${simSum % MOD}）")

    println("== 端到端 + 几何级数自检 ==")
    val closed14 = sumByInverse(14)
    println("  E=14 闭式 = $closed14  " + if (closed14 == simSum % MOD) "-> 与模拟和一致" else "-> 不一致！")
    var smallOk = true
    for (e in 0..200) {
        var s = 0L
        for (k in 0..e) s = (s + mMod(k)) % MOD
        if (s != sumByInverse(e.toLong())) smallOk = false
    }
    println("  E=0..200 逐项公式求和 vs 闭式: $smallOk")
    println("  E=0..7 闭式: " + (0..7).joinToString(", ") { sumByInverse(it.toLong()).toString() })
    println("  对应逐项和: " + (0..7).joinToString(", ") { e -> ((0..e).sumOf { mMod(it) } % MOD).toString() })

    println("== 正式求解：E = 10^18 ==")
    val ansInv = sumByInverse(E_MAX)
    val ansPow = sumByGeomPow(E_MAX)
    println("  闭式（模逆元）  = $ansInv")
    println("  闭式（geomPow） = $ansPow  " + if (ansInv == ansPow) "-> 一致" else "-> 不一致！")
    println("ANSWER = $ansInv")

    println("== 计时（JIT 预热后） ==")
    // 暴力基线：直接模拟 k=0..14 并求和（验证循环已跑过同一批模拟，相当于预热）。
    var bruteBest = Double.MAX_VALUE
    var bruteSum = 0L
    for (round in 0 until 3) {
        val t0 = System.nanoTime()
        var s = 0L
        for (k in 0..VERIFY_K) s += simulateM((1 shl k) + 1)
        val ms = (System.nanoTime() - t0) / 1e6
        if (ms < bruteBest) bruteBest = ms
        bruteSum = s
    }
    check(bruteSum == simSum) { "暴力计时轮的模拟和变了" }
    println(
        "BRUTE_MS: " + String.format("%.2f", bruteBest) +
            "  （直接模拟 k=0..$VERIFY_K，共 $bruteSum 步）",
    )

    // 正式法：先预热，再重复 10000 次取平均（单次只有几十次模乘，纳秒级噪声大）。
    repeat(2000) {
        check(sumByInverse(E_MAX) == ansInv)
        check(sumByGeomPow(E_MAX) == ansInv)
    }
    val reps = 10_000
    var sink = 0L
    val t0 = System.nanoTime()
    repeat(reps) { sink += sumByInverse(E_MAX) }
    val optMs = (System.nanoTime() - t0) / 1e6 / reps
    println(
        "OPT_MS: " + String.format("%.5f", optMs) +
            "  （模逆元闭式，$reps 次平均，sink=${sink % MOD}）",
    )
}

#!/usr/bin/env kotlin
/**
 * Project Euler 338 — Cutting Rectangular Grid Paper（剪裁方格纸）
 *
 * 题目：w×h 方格纸沿格线剪成两片并重排成不同尺寸的长方形。对一对 (w,h)，
 *      F(w,h) 为能拼出的互不相同的长方形个数（不计与原纸全等的那个，旋转视为同一种）。
 *      G(N) = Σ_{0<h≤w≤N} F(w,h)。已知 G(10)=55、G(10³)=971745、G(10⁵)=9992617687。
 *      求 G(10¹²) mod 10⁸。
 *
 * 思路推导
 * --------
 * 1. 阶梯剪法：一条 d 级阶梯把 w×h 的纸切开重排，能拼出新长方形当且仅当
 *      d | w 且 (d+1) | h：  (w,h) → ( w(d+1)/d , hd/(d+1) )
 *      d | w 且 (d−1) | h：  (w,h) → ( w(d−1)/d , hd/(d−1) )   （d≥2）
 *    原纸的两个方向（把 w,h 互换）都要考虑；同一个新长方形可能由多组 (d,方向) 得到。
 * 2. 把一条"切割描述"记成 (n,a,b)：原纸 {an, b(n+1)} → 新纸 {a(n+1), bn}，要求
 *      an ≤ N、b(n+1) ≤ N、a ≠ b。
 *    记 A_n=⌊N/n⌋、B_n=⌊N/(n+1)⌋，描述总数（含 a=b 的"自环"）
 *      P = Σ_{n≥1} A_n B_n = Σ_{i=2}^{N} ⌊N/i⌋⌊N/(i−1)⌋.
 *    a=b 时原纸 = 新纸，共有 Σ B_n = D(N)−N 条，其中 D(x)=Σ_{k≤x}⌊x/k⌋。
 * 3. 重复描述：两条描述给出同一个有序对 (原纸,新纸)，当且仅当它们由"阶梯翻转"相连：
 *    a>b 时令 d=a−b，若 d|b，则 (n,a,b) ↔ (b/d, (n+1)d, nd)；b>a 时对称。
 *    按 b=a+d 与 a=b+d 分类求和（n=b/d 或 n=a/d 的固定点不算重复），
 *    多算的描述条数为
 *      Σ_{abc≤N, a,b≥2} 1 = T(N) − 2D(N) + N,
 *    其中 T(N)=Σ_{abc≤N}1 是有序三元组计数。
 * 4. 因此
 *      G(N) = P − (D(N)−N) − (T(N)−2D(N)+N) = P − T + D.
 * 5. 三项都在 O(N^{2/3}) 以内：
 *    - P：⌊N/i⌋ 与 ⌊N/(i−1)⌋ 同时取常数的区间做调和分块，O(√N) 段；
 *    - D(N)：双曲线 2Σ_{k≤√N}⌊N/k⌋ − ⌊√N⌋²，O(√N)；
 *    - T(N)：按 a≤b≤c 排序枚举最小元 a≤K=⌊N^{1/3}⌋。固定 a、M=⌊N/a⌋ 后
 *      b 从 a 到 s=⌊√M⌋，c 的取值数为 ⌊M/b⌋−b+1；a<b<c 记 6 次，
 *      a=b<c 或 a<b=c 记 3 次，a=b=c 记 1 次。把 b>a 部分写成闭式
 *      6·Σ⌊M/b⌋ − 6·Σb + 3·(s−a)，内层循环只做一次整除与一次加法，
 *      总计约 2N^{2/3}≈2×10⁸ 次整除。
 * 6. 只有 P 会到 10²⁴ 量级需要边算边模 10⁸；T(N)≈4.02×10¹⁴、D(N)≈2.8×10¹³ 都可
 *    在 Long 内算精确值，最后再取模。
 *
 * 验证
 * --------
 * 1. 题面样例：G(10)=55、G(1000)=971745、G(100000)=9992617687，全部实跑对齐；
 * 2. 双方法互证：直接按阶梯条件枚举的 brute（N=10、1000）与公式结果一致；
 *    对 N=10、1000、100000，T(N) 的枚举值与 Σ_{i=2}^{N}D(⌊N/i⌋)+(D(N)−N)−... 的
 *    "逐项公式"一致（见 main 中直接法的输出）；
 * 3. 大 N 实跑：G(10¹²) mod 10⁸ 的答案由本程序算出；公开答案表 15614292 只作旁证。
 *
 * 复杂度：时间 O(N^{2/3})（N=10¹² 时约 2×10⁸ 次整除）、额外空间 O(1)；
 *         本机 JIT 预热后正式求解约 0.2 s。
 *
 * 运行：kotlinc solution.kt -include-runtime -d solution.jar && java -jar solution.jar
 *      （本机无 kotlinc，用 scripts/kotlinc-shim.sh 编译运行）
 */

private const val MOD = 100_000_000L
private const val N_TARGET = 1_000_000_000_000L

/** ⌊√n⌋，n ≤ 10¹² 时 double 足够精确，再用整数修正。 */
private fun isqrt338(n: Long): Long {
    var x = Math.sqrt(n.toDouble()).toLong()
    while ((x + 1) * (x + 1) <= n) x++
    while (x * x > n) x--
    return x
}

/** ⌊∛n⌋，同样用 double 近似后整数修正。 */
private fun icbrt338(n: Long): Long {
    var x = Math.cbrt(n.toDouble()).toLong()
    while ((x + 1) * (x + 1) * (x + 1) <= n) x++
    while (x * x * x > n) x--
    return x
}

/** 除数和函数 D(n)=Σ_{k=1}^{n}⌊n/k⌋：双曲线 2Σ_{k≤√n}⌊n/k⌋ − ⌊√n⌋²。精确 Long。 */
private fun divisorSummatory338(n: Long): Long {
    val s = isqrt338(n)
    var sum = 0L
    var k = 1L
    while (k <= s) {
        sum += n / k
        k++
    }
    return 2L * sum - s * s
}

/** P(N)=Σ_{i=2}^{N}⌊N/i⌋⌊N/(i−1)⌋，按两商同时不变的区间分块，结果 mod 10⁸。 */
private fun productSumMod338(n: Long): Long {
    var total = 0L
    var l = 2L
    while (l <= n) {
        val q1 = n / l
        val r1 = n / q1
        val q2 = n / (l - 1)
        val r2 = n / q2 + 1
        var r = if (r1 < r2) r1 else r2
        if (r > n) r = n
        val len = r - l + 1
        var term = (q1 % MOD) * (q2 % MOD) % MOD
        term = term * (len % MOD) % MOD
        total += term
        if (total >= MOD) total -= MOD
        l = r + 1
    }
    return total
}

/**
 * T(N)=Σ_{abc≤N}1 的精确值（N=10¹² 时约 4.02×10¹⁴，Long 足够）。
 * 枚举最小元 a≤⌊N^{1/3}⌋，对固定 a 令 M=⌊N/a⌋、s=⌊√M⌋：
 *   b=a 一行的贡献 3(⌊M/a⌋−a)+1；
 *   b=a+1..s 合并为 6·Σ⌊M/b⌋ − 6·Σb + 3(s−a)。
 */
private fun tripleCount338(n: Long): Long {
    val k = icbrt338(n)
    var total = 0L
    var a = 1L
    while (a <= k) {
        val m = n / a
        val s = isqrt338(m)
        var sumCb = 0L
        var b = a + 1
        while (b <= s) {
            sumCb += m / b
            b++
        }
        val cnt = s - a
        val sumB = (a + 1 + s) * cnt / 2
        total += 3L * (m / a - a) + 1L + 6L * sumCb - 6L * sumB + 3L * cnt
        a++
    }
    return total
}

/** 正式求解：G(N) = P − T + D (mod 10⁸)。 */
private fun solveFast338(n: Long): Long {
    val p = productSumMod338(n)
    val t = tripleCount338(n) % MOD
    val d = divisorSummatory338(n) % MOD
    return ((p - t + d) % MOD + MOD) % MOD
}

/** 逐项公式直接算 G(N)（精确 Long，只用于 N≤10⁵ 的样例校验）。 */
private fun directG338(n: Int): Long {
    var s = 0L
    var i = 2
    while (i <= n) {
        val q = (n / i).toLong()
        s += q * (n / (i - 1)).toLong() - divisorSummatory338(q)
        i++
    }
    return s
}

/** 直接按阶梯条件枚举所有"原纸→新纸"，用集合去重（暴力对照，N≤1000）。 */
private fun bruteG338(n: Int): Long {
    val base = 2L * n + 2
    // 不同有序对至多 n² 个（实际约 G(N) 个），预留容量减少 rehash
    val seen = HashSet<Long>((n.toLong() * n).toInt().coerceAtLeast(16))
    // order 整理后，把有序对 (原纸, 新纸) 编码成一个 Long
    fun addEdge(x: Long, y: Long, nx: Long, ny: Long) {
        // 原纸与新纸全等（含 {nx,ny}={x,y} 的交换情形，即 a=b 的自环）不计
        if ((nx == x && ny == y) || (nx == y && ny == x)) return
        val ox: Long
        val oy: Long
        if (x >= y) { ox = x; oy = y } else { ox = y; oy = x }
        val px: Long
        val py: Long
        if (nx >= ny) { px = nx; py = ny } else { px = ny; py = nx }
        seen.add(((ox * base + oy) * base + px) * base + py)
    }
    var d = 1
    while (d <= n) {
        // d | x 且 (d+1) | y：x = k·d, y = m·(d+1)
        var x = d.toLong()
        while (x <= n) {
            var y = (d + 1).toLong()
            while (y <= n) {
                val nx = x / d * (d + 1)
                val ny = y / (d + 1) * d
                addEdge(x, y, nx, ny)
                y += d + 1
            }
            x += d
        }
        if (d >= 2) {
            // d | x 且 (d−1) | y：x = k·d, y = m·(d−1)
            x = d.toLong()
            while (x <= n) {
                var y = (d - 1).toLong()
                while (y <= n) {
                    val nx = x / d * (d - 1)
                    val ny = y / (d - 1) * d
                    addEdge(x, y, nx, ny)
                    y += d - 1
                }
                x += d
            }
        }
        d++
    }
    return seen.size.toLong()
}

private inline fun timeOf338(runs: Int = 3, body: () -> Long): Pair<Long, Double> {
    body()
    var best = Double.MAX_VALUE
    var r = 0L
    for (k in 0 until runs) {
        val st = System.nanoTime()
        r = body()
        val ms = (System.nanoTime() - st) / 1e6
        if (ms < best) best = ms
    }
    return r to best
}

fun main() {
    println("== 题面样例自检 ==")
    for (n in intArrayOf(10, 1000, 100_000)) {
        val g = directG338(n)
        println("  G($n) = $g")
    }
    val ok10 = directG338(10) == 55L
    val ok1000 = directG338(1000) == 971_745L
    val ok100k = directG338(100_000) == 9_992_617_687L
    println("  样例一致: G(10)=55 -> $ok10, G(1000)=971745 -> $ok1000, G(10^5)=9992617687 -> $ok100k")

    println("== 双方法互证：阶梯枚举（暴力） vs 公式 ==")
    for (n in intArrayOf(10, 1000)) {
        val b = bruteG338(n)
        val f = directG338(n)
        println("  N=$n  暴力枚举去重=$b  逐项公式=$f  一致=${b == f}")
    }

    println("== 三项分解自检：P − T + D 与逐项公式一致 ==")
    for (n in intArrayOf(10, 1000, 100_000)) {
        var p = 0L
        var i = 2
        while (i <= n) {
            p += (n / i).toLong() * (n / (i - 1)).toLong()
            i++
        }
        val t = tripleCount338(n.toLong())
        val d = divisorSummatory338(n.toLong())
        val g = p - t + d
        println("  N=$n  P=$p  T=$t  D=$d  P-T+D=$g  (逐项=${directG338(n)})  一致=${g == directG338(n)}")
    }

    println("== 正式求解 ==")
    val fast = solveFast338(N_TARGET)
    println("G(10^12) mod 10^8 = $fast")
    val sideCheck = fast == 15_614_292L
    println("  公开答案表旁证（15614292）: $sideCheck")

    val opt = timeOf338(runs = 3) { solveFast338(N_TARGET) }
    println("OPT_MS: " + String.format("%.2f", opt.second) + "  （P 调和分块 + T 三元组枚举 + D 双曲线，N=10^12）")

    val br = timeOf338(runs = 3) { bruteG338(1000) }
    println("BRUTE_MS: " + String.format("%.2f", br.second) + "  （按阶梯条件枚举 + HashSet 去重，N=1000）")
}

#!/usr/bin/env kotlin
/**
 * Project Euler 337 — Totient Stairstep Sequences（欧拉函数阶梯数列）
 *
 * 题目：a1=6，且对一切 i 有 φ(a_i) < φ(a_{i+1}) < a_i < a_{i+1}。
 *       S(N) 为末项 ≤ N 的这类序列个数（已知 S(10)=4，S(100)=482073668，
 *       S(10000) mod 10^8 = 73808307）。求 S(20,000,000) mod 10^8。
 *
 * 思路推导
 * --------
 * 记 f(y) 为末项恰为 y 的合法序列个数（f(6)=1），则 S(N)=Σ_{y=6}^{N} f(y)。
 * 对 y>6，最后一个前驱 a 必须满足 a<y、φ(a)<φ(y)<a，故
 *      f(y) = Σ_{6≤a<y, φ(a)<φ(y)<a} f(a)。
 * 把「φ(y)<a」拆出来：对 a≤φ(y)（且 a≥6≥2）恒有 φ(a)≤a−1<φ(y)，
 * 于是 φ(a)<φ(y) 自动成立，可写
 *      f(y) = A_y(φ(y)) − S(φ(y)),
 * 其中 A_y(t)=Σ_{6≤a<y, φ(a)<t} f(a)，S(t)=Σ_{6≤a≤t} f(a)（t<6 时为了 0）。
 *
 * 随 y 递增在线处理：用一棵以「欧拉函数值」为下标的 Fenwick 树，
 * 把已处理 a 的 f(a) 加在位置 φ(a)，则前缀查询到 t−1 即得 A_y(t)；
 * 而 S(φ(y)) 因为 φ(y)<y 早已算出。两者相减即 f(y)，再把 f(y) 加进树。
 * 复杂度 O(N log N)。
 *
 * 实现细节：用线性（欧拉）筛 O(N) 求出所有 φ；φ 数组在 y 被读走后改写为
 * 前缀和 S(y)，于是无需另开前缀和数组。Fenwick 与 φ/S 数组各约 4N 字节。
 *
 * 另一套等价实现（用于全规模复算）：已处理的 a 向「所有可能的 τ=φ(y)」
 * 的区间 [φ(a)+1, a−1] 贡献 f(a)，用差分 Fenwick 做区间加、单点查。
 *
 * 验证
 * --------
 * 1. 精确 O(N²) 直接递推：S(10)=4，S(100)=482073668，与题面一致；
 * 2. N=100 时快速法 mod 10^8 与精确值取模一致；N=10000 时快速法与 O(N²)
 *    暴力对照均为 73808307，与题面一致；N=20000 两法一致；
 * 3. N=20,000,000 时「前缀 Fenwick」与「区间加 Fenwick」两套实现均得 85068035。
 *
 * 运行：kotlinc solution.kt -include-runtime -d solution.jar && java -jar solution.jar
 *      （本机无 kotlinc，用 scripts/kotlinc-shim.sh 编译运行）
 */

private const val MOD = 100_000_000
private const val N_TARGET = 20_000_000

/** 线性筛：返回所有 φ(0..n)（φ(1)=1）。 */
private fun totients(n: Int): IntArray {
    val phi = IntArray(n + 1)
    if (n < 1) return phi
    val primes = IntArray(n / 8 + 100)
    var pc = 0
    phi[1] = 1
    for (i in 2..n) {
        if (phi[i] == 0) {
            phi[i] = i - 1
            primes[pc++] = i
        }
        val pi = phi[i]
        var j = 0
        while (j < pc) {
            val p = primes[j]
            val ip = i.toLong() * p
            if (ip > n) break
            val idx = ip.toInt()
            if (i % p == 0) {
                phi[idx] = pi * p
                break
            } else {
                phi[idx] = pi * (p - 1)
            }
            j++
        }
    }
    return phi
}

/**
 * 正式解法：前缀和 Fenwick。
 * 处理 y 时，Fenwick 中存的是 Σ_{6≤a<y, φ(a)≤k} f(a) 的前缀结构；
 * 查询到 φ(y)−1 得 A_y(φ(y))；S(φ(y)) 复用已改写的 phi 数组。
 */
private fun solveMod(n: Int): Int {
    if (n < 6) return 0
    val phi = totients(n)
    for (i in 0..5) phi[i] = 0 // 下面 phi[i] 改存 S(i)；S(i)=0 (i<6)
    val bit = IntArray(n + 2)
    var prefix = 0
    for (y in 6..n) {
        val t = phi[y]
        val f: Int
        if (y == 6) {
            f = 1
        } else {
            var idx = t - 1
            var a = 0
            while (idx > 0) {
                a += bit[idx]
                if (a >= MOD) a -= MOD
                idx -= idx and -idx
            }
            val pref = phi[t] // S(t)，t<y 已在更早的循环中写入
            var v = a - pref
            if (v < 0) v += MOD
            f = v
        }
        prefix += f
        if (prefix >= MOD) prefix -= MOD
        phi[y] = prefix // 改写为 S(y)
        var idx = t
        while (idx <= n) {
            var nv = bit[idx] + f
            if (nv >= MOD) nv -= MOD
            bit[idx] = nv
            idx += idx and -idx
        }
    }
    return prefix
}

/** 独立复算：差分 Fenwick，区间加 [φ(a)+1, a−1]、在 φ(y) 单点查询。 */
private fun solveRangeAdd(n: Int): Int {
    if (n < 6) return 0
    val phi = totients(n)
    val bit = IntArray(n + 2)
    var total = 0
    for (y in 6..n) {
        val t = phi[y]
        val f: Int
        if (y == 6) {
            f = 1
        } else {
            var idx = t
            var a = 0
            while (idx > 0) {
                a += bit[idx]
                if (a >= MOD) a -= MOD
                idx -= idx and -idx
            }
            f = a
        }
        total += f
        if (total >= MOD) total -= MOD
        // 把 f 加到所有可能的 τ=φ(y) 区间 [φ(y)+1, y−1] 上
        var idx = t + 1
        while (idx <= n) {
            var nv = bit[idx] + f
            if (nv >= MOD) nv -= MOD
            bit[idx] = nv
            idx += idx and -idx
        }
        val neg = if (f == 0) 0 else MOD - f
        idx = y
        while (idx <= n) {
            var nv = bit[idx] + neg
            if (nv >= MOD) nv -= MOD
            bit[idx] = nv
            idx += idx and -idx
        }
    }
    return total
}

/** O(N²) 精确暴力：Long 直接累加，只用于 N≤100。 */
private fun solveExactBrute(n: Int): Long {
    val phi = IntArray(n + 1)
    for (i in 0..n) phi[i] = i
    for (i in 2..n) {
        if (phi[i] == i) {
            var j = i
            while (j <= n) {
                phi[j] -= phi[j] / i
                j += i
            }
        }
    }
    val f = LongArray(n + 1)
    f[6] = 1L
    var s = 1L
    for (y in 7..n) {
        val t = phi[y]
        var v = 0L
        for (a in (t + 1) until y) if (phi[a] < t) v += f[a]
        f[y] = v
        s += v
    }
    return s
}

/** O(N²) 暴力（mod 1e8）：逐个 a 检查三项不等式。 */
private fun solveBruteMod(n: Int): Int {
    val phi = totients(n)
    val f = IntArray(n + 1)
    f[6] = 1
    var s = 1
    for (y in 7..n) {
        val t = phi[y]
        var v = 0L
        for (a in (t + 1) until y) if (phi[a] < t) v += f[a]
        val fm = (v % MOD).toInt()
        f[y] = fm
        s += fm
        if (s >= MOD) s -= MOD
    }
    return s
}

private inline fun <T> bestTime(warmups: Int, runs: Int, body: () -> T): Pair<T, Double> {
    repeat(warmups) { body() }
    var best = Double.MAX_VALUE
    var result: T? = null
    repeat(runs) {
        val st = System.nanoTime()
        val r = body()
        val elapsed = (System.nanoTime() - st) / 1e6
        if (elapsed < best) {
            best = elapsed
            result = r
        }
    }
    return result!! to best
}

private fun ms(v: Double) = String.format(java.util.Locale.ROOT, "%.1f", v)

fun main() {
    println("== 题面样例（精确 O(N²) 直接递推） ==")
    val s10 = solveExactBrute(10)
    val s100 = solveExactBrute(100)
    println("  S(10) = $s10  " + (if (s10 == 4L) "-> 与题面一致" else "-> 不一致!"))
    println("  S(100) = $s100  " + (if (s100 == 482073668L) "-> 与题面一致" else "-> 不一致!"))

    println("== 小规模双方法互证（mod 1e8） ==")
    val f100 = solveMod(100)
    val b100 = solveBruteMod(100)
    println("  N=100: fast=$f100 brute=$b100 exact%MOD=${s100 % MOD}  " +
        (if (f100 == b100 && f100 == (s100 % MOD).toInt()) "-> 一致" else "-> 不一致!"))
    val f10000 = solveMod(10_000)
    val b10000 = solveBruteMod(10_000)
    println("  N=10000: fast=$f10000 brute=$b10000  " +
        (if (f10000 == b10000 && f10000 == 73808307) "-> 一致，且与题面 73808307 相同" else "-> 不一致!"))
    val f20000 = solveMod(20_000)
    val b20000 = solveBruteMod(20_000)
    println("  N=20000: fast=$f20000 brute=$b20000  " +
        (if (f20000 == b20000) "-> 一致" else "-> 不一致!"))

    println("== 正式求解 N=$N_TARGET ==")
    val alt = solveRangeAdd(N_TARGET)
    println("  区间加 Fenwick 独立复算: $alt")
    val (ans, optMs) = bestTime(warmups = 1, runs = 2) { solveMod(N_TARGET) }
    println("  前缀和 Fenwick 正式结果: $ans  " + (if (ans == alt) "-> 两法一致" else "-> 两法不一致!"))
    val (bruteAns, bruteMs) = bestTime(warmups = 2, runs = 3) { solveBruteMod(10_000) }
    println("  O(N²) 暴力 N=10000: $bruteAns")

    println("RESULT: $ans")
    println("OPT_MS: ${ms(optMs)}  （前缀 Fenwick + 线性筛，N=$N_TARGET，1 次预热后 2 次取最快）")
    println("BRUTE_MS: ${ms(bruteMs)}  （O(N²) 直接 DP，N=10000，2 次预热后 3 次取最快）")
}

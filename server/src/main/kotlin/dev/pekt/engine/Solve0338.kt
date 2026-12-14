package dev.pekt.engine

/**
 * PE 338 — Cutting Rectangular Grid Paper（剪裁方格纸）
 *
 * 题目：w×h 方格纸沿格线剪成两片并重排成不同尺寸的长方形，F(w,h) 为可拼出的不同
 *      长方形数（不计原纸，旋转视为同一种）；G(N)=Σ_{0<h≤w≤N}F(w,h)。
 *      已知 G(10)=55、G(10³)=971745、G(10⁵)=9992617687，求 G(10¹²) mod 10⁸。
 *
 * 推导（详见 content/problems/0338/solution.kt 头部与 0338/analysis.md）：
 *
 *   1. 阶梯剪法：d 级阶梯把 w×h 换新矩形当且仅当 d|w 且 (d±1)|h，新尺寸为
 *        ( w(d+1)/d, hd/(d+1) )  或  ( w(d−1)/d, hd/(d−1) )  （d≥2）。
 *      把一条"切割描述"记成 (n,a,b)：{an, b(n+1)} → {a(n+1), bn}，an≤N、b(n+1)≤N。
 *   2. 描述总数（含 a=b 自环）P = Σ_{n≥1}⌊N/n⌋⌊N/(n+1)⌋ = Σ_{i=2}^{N}⌊N/i⌋⌊N/(i−1)⌋；
 *      自环 Σ⌊N/(n+1)⌋ = D(N)−N，D(x)=Σ_{k≤x}⌊x/k⌋。
 *   3. 重复描述由"阶梯翻转"产生：a>b 时若 (a−b)|b，则 (n,a,b)↔(b/(a−b), (n+1)(a−b), n(a−b))；
 *      b>a 对称。按差分类计数得多算条数 = Σ_{abc≤N,a,b≥2}1 = T(N)−2D(N)+N。
 *   4. 故 G(N) = P − T + D，其中 T(N)=Σ_{abc≤N}1 为有序三元组计数。
 *   5. P 用两商同时不变的调和分块 O(√N)；D 用双曲线 O(√N)；T 按 a≤b≤c 枚举最小元
 *      a≤K=⌊N^{1/3}⌋，对每个 a 把内层 b 循环压成「一次整除 + 一次加」，约 2N^{2/3} 次。
 *
 * 自证：G(10)=55、G(1000)=971745、G(100000)=9992617687 实跑一致；N=10、1000 上按阶梯
 *      条件枚举去重的暴力法与公式一致。最终答案 15614292。本机 JIT 预热后约 0.17 s。
 */
internal fun solve0338Impl(): Long {
    val mod = 100_000_000L
    val n = 1_000_000_000_000L

    // D(N) = 2Σ_{k≤√N}⌊N/k⌋ − ⌊√N⌋²（精确 Long，约 2.8×10¹³）
    val s = isqrt338(n)
    var dsum = 0L
    var k = 1L
    while (k <= s) {
        dsum += n / k
        k++
    }
    val d = 2L * dsum - s * s

    // P(N) = Σ_{i=2}^{N}⌊N/i⌋⌊N/(i−1)⌋，按两商同时不变的区间分块，边算边模
    var p = 0L
    var l = 2L
    while (l <= n) {
        val q1 = n / l
        val r1 = n / q1
        val q2 = n / (l - 1)
        val r2 = n / q2 + 1
        var r = if (r1 < r2) r1 else r2
        if (r > n) r = n
        var term = (q1 % mod) * (q2 % mod) % mod
        term = term * ((r - l + 1) % mod) % mod
        p += term
        if (p >= mod) p -= mod
        l = r + 1
    }

    // T(N) = Σ_{abc≤N}1（精确 Long，约 4.02×10¹⁴）
    val k3 = icbrt338(n)
    var t = 0L
    var a = 1L
    while (a <= k3) {
        val m = n / a
        val lim = isqrt338(m)
        var sumCb = 0L
        var b = a + 1
        while (b <= lim) {
            sumCb += m / b
            b++
        }
        val cnt = lim - a
        val sumB = (a + 1 + lim) * cnt / 2
        t += 3L * (m / a - a) + 1L + 6L * sumCb - 6L * sumB + 3L * cnt
        a++
    }

    return ((p - t % mod + d % mod) % mod + mod) % mod
}

/** ⌊√n⌋，n ≤ 10¹² 时 double 足够精确，再用整数修正。 */
private fun isqrt338(n: Long): Long {
    var x = Math.sqrt(n.toDouble()).toLong()
    while ((x + 1) * (x + 1) <= n) x++
    while (x * x > n) x--
    return x
}

/** ⌊∛n⌋，同样 double 近似后整数修正。 */
private fun icbrt338(n: Long): Long {
    var x = Math.cbrt(n.toDouble()).toLong()
    while ((x + 1) * (x + 1) * (x + 1) <= n) x++
    while (x * x * x > n) x--
    return x
}

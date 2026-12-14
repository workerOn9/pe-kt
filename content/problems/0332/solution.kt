#!/usr/bin/env kotlin
/**
 * Project Euler 332 — Spherical Triangles（球面三角形）
 *
 * 题目：Z(r) = {(x,y,z) ∈ Z³ : x²+y²+z² = r²}，T(r) 为以 Z(r) 中三点为顶点的非退化球面三角形
 * 集合（三点共大圆即 det = 0，视为退化），A(r) = min_{△∈T(r)} area(△)，
 * 求 Σ_{r=1}^{50} A(r)，四舍五入到 6 位小数。题面样例 A(14) ≈ 3.294040。
 *
 * 面积公式（球面剩余）
 * --------------------
 * 令 u = a/r, v = b/r, w = c/r。单位球面上由 a,b,c 张成的球面三角形面积为
 *     E = 2·atan2(|det(u,v,w)|, 1 + u·v + v·w + w·u)  ∈ (0, 2π)
 * 乘以 r² 得面积。把行列式与点积都乘回 r 的幂，可用纯整数表示：
 *     area(a,b,c) = 2r² · atan2( |det(a,b,c)| , r·(r² + a·b + b·c + c·a) )。
 * 固定 r 时，在 x > 0（等价于 E < π）的候选里 atan2(y,x) 对 y/x 严格递增；而最小者必满足
 * x > 0：r ≥ 1 时 ±r·e_i 六个点都在 Z(r) 上，它们给出的「八面体」三角形球面剩余恒为 π/2
 * （面积 πr²/2），故最小三角形的 E ≤ π/2 < π，从而 x > 0。
 * 于是「哪个三角形最小」可以全程用 64 位整数交叉相乘精确比较，只有最后 50 次求面积才用 atan2。
 *
 * 算法
 * ----
 * 1. 暴力 O(M³)：枚举全部 C(M,3) 个三元组（M = |Z(r)| ≤ 510）。
 *    全体 r 的 C(M,3) 之和 = 85,584,072 —— JVM 上约 0.3–0.4 秒，能跑，但做了大量对称重复。
 * 2. 精确剪枝（正式路径）：Z(r) 与面积在八面体群（坐标符号翻转 + 坐标置换，共 48 个对称）下
 *    不变。每个点经该群都能映到唯一规范代表 (a ≥ b ≥ c ≥ 0)（坐标绝对值降序）。
 *    任一三角形至少有一个顶点 v 是规范点；取把 v 映到规范点的对称 g，则 g(△) 与原三角形同面积
 *    且含规范顶点。于是「至少含一个规范点」的三角形构成全体三角形轨道的一个精确覆盖：
 *        Σ_r |canon(r)|·C(|Z(r)|, 2) = 6,806,301（约为全量的 1/12.57；canon 共 211 个）
 *    这是精确穷举，不是启发式，无需任何误差容忍。
 * 3. 对照反例：k 近邻（局部性）剪枝会漏。最小面积三角形可以又长又薄：r = 33 的获胜三角形
 *    三条边长 0.748 / 0.983 / 1.731 rad（最长边近 99°）；r = 39 的最长边 1.423 rad。
 *    实测 k = 64 时仍漏掉 r = 33、39 两个 r（main 第 3 节打印）。故不能以「近邻」换正确性。
 *
 * 验证（main 内逐项打印）
 * -----------------------
 * a) A(14) = 3.294040110678…，四舍五入 3.294040，与题面一致；
 * b) 暴力 O(M³) 与对称剪枝在全部 50 个 r 上得到完全相同的精确比值 y/x（交叉相乘相等）；
 * c) 对每个 r 的获胜三角形，另用余弦定理求三边 + L'Huilier 公式重算面积，与 atan2 公式吻合
 *    （L'Huilier 在薄三角形上有 ~1e-9 量级数值损失，容差取 1e-7）；
 * d) r = 1,2,4,8,16,32 时 |Z(r)| = 6（只有八面体顶点），A(r) = πr²/2；
 * e) 规范点覆盖性：以 r = 45 为例逐点核对，510 个点的绝对值降序形式都在 canon 集合中；
 * f) 单一答案：Σ A(r) 用双精度累加，打印 12 位与四舍五入 6 位。
 *
 * 运行
 * ----
 * OUTDIR=/tmp/kc-332 bash scripts/kotlinc-shim.sh content/problems/0332/solution.kt
 * java -cp /tmp/kc-332:/Users/samuel/.gradle/caches/modules-2/files-2.1/org.jetbrains.kotlin/kotlin-stdlib/2.1.21/97a0975aa19d925e109537af60eb46902920015c/kotlin-stdlib-2.1.21.jar SolutionKt
 */

import java.util.Locale
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.sqrt
import kotlin.math.tan

// ═══════════════════════ 1. 格点球面与精确比较 ═══════════════════════

/** Z(r) 的坐标数组（三个等长 IntArray 代替对象数组，热循环里没有指针追逐）。 */
private class Lattice(val xs: IntArray, val ys: IntArray, val zs: IntArray) {
    val m: Int get() = xs.size
}

/** 枚举 x²+y²+z²=r² 的所有整数解（含所有符号与排列）。 */
private fun lattice(r: Int): Lattice {
    val xs = ArrayList<Int>()
    val ys = ArrayList<Int>()
    val zs = ArrayList<Int>()
    val rr = r * r
    for (x in -r..r) {
        for (y in -r..r) {
            val z2 = rr - x * x - y * y
            if (z2 < 0) continue
            var z = Math.sqrt(z2.toDouble()).toInt()
            while (z * z > z2) z--
            while ((z + 1) * (z + 1) <= z2) z++
            if (z * z == z2) {
                xs.add(x); ys.add(y); zs.add(z)
                if (z != 0) { xs.add(x); ys.add(y); zs.add(-z) }
            }
        }
    }
    return Lattice(xs.toIntArray(), ys.toIntArray(), zs.toIntArray())
}

/**
 * 最优三角形：y = |det(a,b,c)|，x = r·(r² + a·b + b·c + c·a)，两者都是精确整数；
 * 下标 (i,j,k) 指向 Lattice 中三个顶点，供独立复核。
 */
private class Best(val y: Long, val x: Long, val i: Int, val j: Int, val k: Int) {
    fun area(r: Int): Double = (r.toDouble() * r) * 2.0 * atan2(y.toDouble(), x.toDouble())
}

/**
 * 暴力：枚举全部 C(M,3) 个三元组。det ≠ 0 才非退化；x > 0 时 E < π，而八面体三角形给出 E = π/2，
 * 故最小者必在 x > 0 的候选中（x ≤ 0 的三角形 E ≥ π，不可能最小）。
 * 用 Long 交叉相乘 y1·x2 < y2·x1 精确比较（y·x ≤ r³·4r³ = 4r⁶，r=50 时 6.25×10¹⁰，Long 安全）。
 */
private fun bruteBest(r: Int, lat: Lattice): Best {
    val xs = lat.xs; val ys = lat.ys; val zs = lat.zs
    val m = lat.m
    val rr = r * r
    val rl = r.toLong()
    var by = -1L; var bx = 1L; var bi = -1; var bj = -1; var bk = -1
    for (i in 0 until m - 2) {
        val ax = xs[i]; val ay = ys[i]; val az = zs[i]
        for (j in i + 1 until m - 1) {
            val gx = xs[j]; val gy = ys[j]; val gz = zs[j]
            val cx = ay * gz - az * gy
            val cy = az * gx - ax * gz
            val cz = ax * gy - ay * gx
            val ab = ax * gx + ay * gy + az * gz
            for (k in j + 1 until m) {
                val dx = xs[k]; val dy = ys[k]; val dz = zs[k]
                val det = cx * dx + cy * dy + cz * dz
                if (det == 0) continue
                val y = if (det < 0) -det.toLong() else det.toLong()
                val x = rl * (rr + ab + ax * dx + ay * dy + az * dz + gx * dx + gy * dy + gz * dz)
                if (x > 0 && (by < 0 || y * bx < by * x)) {
                    by = y; bx = x; bi = i; bj = j; bk = k
                }
            }
        }
    }
    check(by >= 0) { "r=$r：没有找到非退化三角形" }
    return Best(by, bx, bi, bj, bk)
}

/**
 * 精确剪枝：只把「规范顶点」（绝对值降序：x ≥ y ≥ z ≥ 0）当第一个顶点，其余两点仍取遍全 Z(r)。
 * 任一三角形经八面体群总可把某个顶点送到规范点且保面积，故覆盖是精确的。
 */
private fun sortedBest(r: Int, lat: Lattice): Best {
    val xs = lat.xs; val ys = lat.ys; val zs = lat.zs
    val m = lat.m
    val rr = r * r
    val rl = r.toLong()
    var by = -1L; var bx = 1L; var bi = -1; var bj = -1; var bk = -1
    for (a in 0 until m) {
        val ax = xs[a]; val ay = ys[a]; val az = zs[a]
        if (!(ax >= ay && ay >= az && az >= 0)) continue      // 规范点判定
        for (j in 0 until m - 1) {
            val gx = xs[j]; val gy = ys[j]; val gz = zs[j]
            val cx = ay * gz - az * gy
            val cy = az * gx - ax * gz
            val cz = ax * gy - ay * gx
            val ab = ax * gx + ay * gy + az * gz
            for (k in j + 1 until m) {
                val dx = xs[k]; val dy = ys[k]; val dz = zs[k]
                val det = cx * dx + cy * dy + cz * dz
                if (det == 0) continue
                val y = if (det < 0) -det.toLong() else det.toLong()
                val x = rl * (rr + ab + ax * dx + ay * dy + az * dz + gx * dx + gy * dy + gz * dz)
                if (x > 0 && (by < 0 || y * bx < by * x)) {
                    by = y; bx = x; bi = a; bj = j; bk = k
                }
            }
        }
    }
    check(by >= 0) { "r=$r：对称剪枝未找到非退化三角形" }
    return Best(by, bx, bi, bj, bk)
}

// ═══════════════════════ 2. 独立复核与反例实验 ═══════════════════════

/** 用余弦定理求三边 + L'Huilier 公式重算面积（与行列式 atan2 公式完全独立的路径）。 */
private fun lhuilierArea(r: Int, lat: Lattice, b: Best): Double {
    val rr = (r * r).toDouble()
    fun side(i: Int, j: Int): Double {
        val dot = (lat.xs[i].toLong() * lat.xs[j] + lat.ys[i].toLong() * lat.ys[j] +
            lat.zs[i].toLong() * lat.zs[j]).toDouble()
        return acos((dot / rr).coerceIn(-1.0, 1.0))
    }
    val alpha = side(b.j, b.k)
    val beta = side(b.i, b.k)
    val gamma = side(b.i, b.j)
    val s = (alpha + beta + gamma) / 2.0
    val t = tan(s / 2.0) * tan((s - alpha) / 2.0) * tan((s - beta) / 2.0) * tan((s - gamma) / 2.0)
    return rr * 4.0 * atan(sqrt(t))
}

/**
 * 反例实验：k 近邻候选集（每点取平方弦距最小的 K 个点，枚举它们的两两组合）。
 * 只用来证明「局部性」不可靠，不参与正式答案。
 */
private fun knnBest(r: Int, lat: Lattice, K: Int): Best {
    val xs = lat.xs; val ys = lat.ys; val zs = lat.zs
    val m = lat.m
    val rr = r * r
    val rl = r.toLong()
    var by = -1L; var bx = 1L
    val keys = LongArray(m - 1)
    for (i in 0 until m) {
        val ax = xs[i]; val ay = ys[i]; val az = zs[i]
        var n = 0
        for (j in 0 until m) {
            if (j == i) continue
            val dx = xs[j] - ax; val dy = ys[j] - ay; val dz = zs[j] - az
            keys[n++] = (dx * dx + dy * dy + dz * dz).toLong() * 1024L + j
        }
        keys.sort()
        val lim = minOf(K, n)
        for (p in 0 until lim - 1) {
            val j = (keys[p] and 1023L).toInt()
            val gx = xs[j]; val gy = ys[j]; val gz = zs[j]
            val cx = ay * gz - az * gy
            val cy = az * gx - ax * gz
            val cz = ax * gy - ay * gx
            val ab = ax * gx + ay * gy + az * gz
            for (q in p + 1 until lim) {
                val k = (keys[q] and 1023L).toInt()
                val dx = xs[k]; val dy = ys[k]; val dz = zs[k]
                val det = cx * dx + cy * dy + cz * dz
                if (det == 0) continue
                val y = if (det < 0) -det.toLong() else det.toLong()
                val x = rl * (rr + ab + ax * dx + ay * dy + az * dz + gx * dx + gy * dy + gz * dz)
                if (x > 0 && (by < 0 || y * bx < by * x)) { by = y; bx = x }
            }
        }
    }
    return Best(by, bx, -1, -1, -1)
}

// ═══════════════════════ 3. 计时 ═══════════════════════

private fun bestOfMs(rounds: Int, label: String, block: () -> Unit): Double {
    var best = Double.MAX_VALUE
    for (i in 1..rounds) {
        val t0 = System.nanoTime()
        block()
        val ms = (System.nanoTime() - t0) / 1e6
        if (ms < best) best = ms
        println("  $label 第 $i 轮：${String.format(Locale.US, "%.2f", ms)} ms")
    }
    println("  $label → 取最小：${String.format(Locale.US, "%.2f", best)} ms")
    return best
}

private fun fmt(x: Double, digits: Int): String = String.format(Locale.US, "%.${digits}f", x)

// ═══════════════════════ 4. main ═══════════════════════

fun main() {
    println("== 1. 暴力 O(M³) 与八面体群对称剪枝：逐 r 对拍 ==")
    println("  r    M canon   best y/x        A(r)            brute(ms) sym(ms)")
    var sum = 0.0
    var totalTriples = 0L
    var totalSym = 0L
    var totalM = 0
    var totalCanon = 0
    var worstLhuilier = 0.0
    for (r in 1..50) {
        val lat = lattice(r)
        val t0 = System.nanoTime()
        val brute = bruteBest(r, lat)
        val tb = (System.nanoTime() - t0) / 1e6
        val t1 = System.nanoTime()
        val sym = sortedBest(r, lat)
        val ts = (System.nanoTime() - t1) / 1e6
        // 精确比值必须完全相同（交叉相乘；两个分母都 > 0）
        check(brute.y * sym.x == sym.y * brute.x && brute.y > 0 && sym.y > 0) {
            "r=$r：暴力 ${brute.y}/${brute.x} ≠ 对称剪枝 ${sym.y}/${sym.x}"
        }
        val a = sym.area(r)
        sum += a

        var canon = 0
        for (i in 0 until lat.m) if (lat.xs[i] >= lat.ys[i] && lat.ys[i] >= lat.zs[i] && lat.zs[i] >= 0) canon++
        totalTriples += lat.m.toLong() * (lat.m - 1) * (lat.m - 2) / 6
        totalSym += canon.toLong() * lat.m * (lat.m - 1) / 2
        totalM += lat.m
        totalCanon += canon

        // 独立复核：L'Huilier 公式 vs 行列式公式
        val lh = lhuilierArea(r, lat, sym)
        val diff = abs(lh - a)
        if (diff > worstLhuilier) worstLhuilier = diff
        if (diff > 1e-7) error("r=$r：L'Huilier 面积 $lh 与 atan2 面积 $a 不一致（差 $diff）")

        println(
            "${"%2d".format(r)} ${"%4d".format(lat.m)} ${"%3d".format(canon)}  " +
                "${"%6d".format(sym.y)}/${"%-7d".format(sym.x)} ${fmt(a, 9)}  " +
                "${fmt(tb, 2)} ${fmt(ts, 2)}"
        )
    }
    println("  Σ M = $totalM，Σ canon = $totalCanon，Σ C(M,3) = $totalTriples，Σ canon·C(M,2) = $totalSym")
    println("  最大 |atan2 面积 − L'Huilier 面积| = ${String.format(Locale.US, "%.2e", worstLhuilier)}")
    println("  ✓ 50 个 r 上两种算法精确比值全部一致，两种面积公式全部一致")

    println()
    println("== 2. 题面样例与结构核对 ==")
    run {
        val lat14 = lattice(14)
        val b14 = sortedBest(14, lat14)
        val a14 = b14.area(14)
        println("  A(14) = ${fmt(a14, 12)} → 四舍五入 6 位 = ${fmt(a14, 6)}（题面 3.294040）")
        check(fmt(a14, 6) == "3.294040") { "A(14) 与题面样例不符" }
        // 只有八面体 6 个点的 r：A(r) = π r² / 2
        val octa = intArrayOf(1, 2, 4, 8, 16, 32)
        for (rr in octa) {
            val lat = lattice(rr)
            check(lat.m == 6) { "r=$rr 应有 6 个格点，实得 ${lat.m}" }
            val a = sortedBest(rr, lat).area(rr)
            val expect = Math.PI * rr * rr / 2.0
            check(abs(a - expect) < 1e-9) { "r=$rr：A=$a ≠ πr²/2=$expect" }
        }
        println("  r ∈ {1,2,4,8,16,32} 时 |Z(r)|=6（正八面体），A(r)=πr²/2 ✓")
        // 规范点覆盖性：每个点的绝对值降序形式都在 canon 里
        val totalPts = lattice(45)
        val canonSet = HashSet<Long>()
        for (i in 0 until totalPts.m) {
            val a = totalPts.xs[i]; val b = totalPts.ys[i]; val c = totalPts.zs[i]
            if (a >= b && b >= c && c >= 0) canonSet.add((a.toLong() shl 12) or (b.toLong() shl 6) or c.toLong())
        }
        var covered = 0
        for (i in 0 until totalPts.m) {
            val arr = intArrayOf(abs(totalPts.xs[i]), abs(totalPts.ys[i]), abs(totalPts.zs[i])).sortedDescending()
            if (canonSet.contains((arr[0].toLong() shl 12) or (arr[1].toLong() shl 6) or arr[2].toLong())) covered++
        }
        check(covered == totalPts.m) { "r=45 时规范点只覆盖了 $covered/${totalPts.m} 个点" }
        println("  r=45：全部 ${totalPts.m} 个点都可由八面体群映到 ${canonSet.size} 个规范点之一 ✓")
    }

    println()
    println("== 3. 为什么「k 近邻」局部性剪枝不成立（反例） ==")
    run {
        val K = 64
        val misses = ArrayList<Int>()
        for (r in 1..50) {
            val lat = lattice(r)
            val exact = sortedBest(r, lat)
            val knn = knnBest(r, lat, K)
            if (knn.y * exact.x != exact.y * knn.x) misses.add(r)
        }
        println("  K = $K 时漏掉最小三角形的 r：$misses（共 ${misses.size} 个）")
        for (r in misses) {
            val lat = lattice(r)
            val b = sortedBest(r, lat)
            val alpha = acos((lat.xs[b.j].toLong() * lat.xs[b.k] + lat.ys[b.j].toLong() * lat.ys[b.k] +
                lat.zs[b.j].toLong() * lat.zs[b.k]).toDouble() / (r * r.toDouble()))
            val beta = acos((lat.xs[b.i].toLong() * lat.xs[b.k] + lat.ys[b.i].toLong() * lat.ys[b.k] +
                lat.zs[b.i].toLong() * lat.zs[b.k]).toDouble() / (r * r.toDouble()))
            val gamma = acos((lat.xs[b.i].toLong() * lat.xs[b.j] + lat.ys[b.i].toLong() * lat.ys[b.j] +
                lat.zs[b.i].toLong() * lat.zs[b.j]).toDouble() / (r * r.toDouble()))
            println(
                "  r=$r 的精确最小三角形：三边 ${fmt(alpha, 4)} / ${fmt(beta, 4)} / ${fmt(gamma, 4)} rad，" +
                    "最长边 ${fmt(maxOf(alpha, beta, gamma), 4)} rad"
            )
        }
        check(misses == listOf(33, 39)) { "预期 K=64 只漏 r=33,39，实得 $misses" }
        println("  ✓ 最小面积三角形可以又长又薄（r=33 最长边近 99°），近邻候选集无法保证不漏")
    }

    println()
    println("== 4. 计时（JIT 预热后，best-of-5） ==")
    // 预热（不计时）
    repeat(2) {
        var s = 0.0
        var t = 0.0
        for (r in 1..50) {
            val lat = lattice(r)
            s += bruteBest(r, lat).area(r)
            t += sortedBest(r, lat).area(r)
        }
        check(abs(s - t) < 1e-9)
    }
    val bruteMs = bestOfMs(5, "暴力 O(M³)（全部 r）") {
        var s = 0.0
        for (r in 1..50) s += bruteBest(r, lattice(r)).area(r)
        check(abs(s - sum) < 1e-9)
    }
    val symMs = bestOfMs(5, "八面体群对称剪枝（全部 r）") {
        var s = 0.0
        for (r in 1..50) s += sortedBest(r, lattice(r)).area(r)
        check(abs(s - sum) < 1e-9)
    }
    println("  加速比 = ${String.format(Locale.US, "%.1f", bruteMs / symMs)}×")

    println()
    println("== 5. 最终答案 ==")
    println("  Σ_{r=1}^{50} A(r) = ${fmt(sum, 12)}")
    val answer = fmt(sum, 6)
    println("  ANSWER: $answer")
    println("  （暴力 ${fmt(bruteMs, 2)} ms，对称剪枝 ${fmt(symMs, 2)} ms，JIT 预热 best-of-5）")
}

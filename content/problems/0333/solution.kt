#!/usr/bin/env kotlin
/**
 * Project Euler 333 — Special Partitions（特殊拆分）
 *
 * 题目：把 n 拆成若干形如 2^i·3^j（i,j≥0）的正整数之和，且任意两项互不整除。
 *      P(n)=合法拆分个数。求所有满足 P(q)=1 的素数 q<10^6 之和。
 *      已知 P(11)=2、P(17)=1，且 100 以内这类素数之和为 233。
 *
 * 思路推导
 * --------
 * 1. 3-光滑数 2^i·3^j 的整除关系就是 (i,j) 的逐分量序：
 *      2^a·3^b | 2^c·3^d  ⟺  a≤c 且 b≤d（a,b,c,d≥0）。
 *    于是「任意两项互不整除」的拆分 ⟺ 网格 N² 中的一条反链（antichain）。
 *    注意 1=2^0·3^0 也是合法项，单独的 {1} 就是 n=1 的合法拆分。
 * 2. 把反链按 j 从小到大排序。两项 (i1,j1)、(i2,j2)（j1<j2）不可比 ⟺ i1>i2。
 *    因此合法拆分与「每列 j 至多取一个 i，且 j 递增时 i 严格递减」的选取一一对应。
 * 3. 按列 j=0,1,2,… 递增做 DP：
 *      状态 = (最后选中的 i, 当前和 s)；哨兵 i=STATES 表示「尚未选任何项」。
 *      第 j 列：要么跳过（状态不变），要么选一个 i' < last_i，和增加 2^i'·3^j。
 *      若直接枚举 last_i 与 i' 是 O(#j·#i²·N)；把「last_i > i' 的状态」预存成
 *      后缀和 running，就能 O(#j·#i·N) 完成（见下）。
 * 4. 只需判断 P(n) 是否等于 1，因此每个计数饱和到 2（0/1/2），用 ByteArray 存；
 *      饱和加法与真实加法可交换（min(2, min(2,a)+min(2,b)) = min(2, a+b)）。
 *    对固定列 j 从大 i 往小 i 原地更新：
 *      running[s] 在进入 i 时 = min(2, 哨兵[s] + Σ_{last>i} dp[last][s])，
 *      dp[i][s] ← min(2, dp[i][s] + running[s−v_i])，再把旧的 dp[i][·] 并入 running。
 *    内层 s 从大到小，保证读到的是旧 dp[i][s]；v_i=2^i·3^j 超过 N 的 i 只并入 running。
 * 5. 答案 = 对 q<10^6 的素数中 P(q)=1 者求和。主 DP 算出全部 P(1..10^6−1)；
 *    另写一个转置方向的 DP（按 i 递增、状态为最后选中的 j，j 严格递减）做全表互证，
 *    并用「按定义直接回溯枚举反链」的暴力在 n<10^5 上逐项核对。
 *
 * 验证
 * --------
 * 1. 题面样例：P(11)=2、P(17)=1；
 * 2. 100 以内满足 P(q)=1 的素数之和 = 233（题面给定）；
 * 3. 暴力回溯枚举（不依赖列 DP 的分解，只看任意两项是否整除）在 n<100000 上
 *    与主 DP 的饱和计数逐项相等；
 * 4. 转置方向 DP 与主 DP 在 n<10^6 的整张表上逐项相等，两者给出的答案一致。
 * 5. 实跑答案 = 3053105，与公开答案表一致。
 *
 * 复杂度：主 DP O(J·I·N) 次内层字节运算，J=13（j=0..12）、I=20（i=0..19），
 *         约 2.6·10^8 次（其中约 1.42·10^8 次带移位加法）；
 *         空间 O((I+2)·N) 字节 ≈ 21 MB。暴力回溯按反链条数增长（全范围约 4·10^7 个节点）。
 *
 * 运行：kotlinc solution.kt -include-runtime -d solution.jar && java -jar solution.jar
 *      （本机无 kotlinc，用 scripts/kotlinc-shim.sh 编译运行）
 */

private const val LIMIT = 1_000_000
private const val BRUTE_LIMIT = 100_000

/**
 * 通用「列方向 + 后缀和 + 饱和到 2」的 DP。
 *
 * @param limit   只统计和 s ∈ [0, limit)
 * @param states  状态 0..states-1：上一列选中的指数；states 为哨兵（尚未选过）
 * @param columns 依次处理的列数（同一列至多选一项）
 * @param value   (col, state) → 该项的值；≥ limit 表示该项不可选
 * @return length-limit 的字节数组，r[s] = min(2, 合法拆分个数)，s≥1；r[0]=0
 */
private inline fun columnDP(
    limit: Int,
    states: Int,
    columns: Int,
    value: (col: Int, state: Int) -> Long,
): ByteArray {
    // 第 states 行是哨兵：只有 s=0 处为 1（空选取），全程不变。
    val dp = ByteArray((states + 1) * limit)
    dp[states * limit] = 1
    val running = ByteArray(limit)

    for (col in 0 until columns) {
        // 进入 state=states-1 时，running = 哨兵。
        java.util.Arrays.fill(running, 0)
        running[0] = 1
        for (st in states - 1 downTo 0) {
            val v = value(col, st)
            val base = st * limit
            if (v < limit) {
                val vv = v.toInt()
                var t = limit - 1
                // t >= vv：dp[st][t] 加上「上一状态 i>st 选完后跳到 t−vv」的计数。
                while (t >= vv) {
                    val old = dp[base + t].toInt()
                    var x = old + running[t - vv]
                    if (x > 2) x = 2
                    dp[base + t] = x.toByte()
                    // 旧的 dp[st][t] 并入 running，供更小的 i 使用。
                    var r = running[t] + old
                    if (r > 2) r = 2
                    running[t] = r.toByte()
                    t--
                }
                while (t >= 0) {
                    val old = dp[base + t].toInt()
                    var r = running[t] + old
                    if (r > 2) r = 2
                    running[t] = r.toByte()
                    t--
                }
            } else {
                // 该项超过上限，不能选；但仍要把旧状态并入后缀和。
                var t = limit - 1
                while (t >= 0) {
                    val old = dp[base + t].toInt()
                    var r = running[t] + old
                    if (r > 2) r = 2
                    running[t] = r.toByte()
                    t--
                }
            }
        }
    }

    // 对 n≥1，答案 = Σ_{st<states} dp[st][n]（哨兵只在 n=0 有值）。
    val res = ByteArray(limit)
    for (st in 0 until states) {
        val base = st * limit
        for (s in 1 until limit) {
            var x = res[s] + dp[base + s]
            if (x > 2) x = 2
            res[s] = x.toByte()
        }
    }
    return res
}

/** 主 DP：列 j 递增（j=0..12），状态 = 最后选中的 i（0..19），i 严格递减。 */
private fun countColumnDP(limit: Int): ByteArray {
    var states = 0
    var p2 = 1L
    while (p2 < limit) {
        states++
        p2 = p2 shl 1
    }
    val pow2 = LongArray(states) { 1L shl it }

    var columns = 0
    var p3 = 1L
    while (p3 < limit) {
        columns++
        p3 *= 3
    }
    val pow3 = LongArray(columns) { run {
        var v = 1L
        repeat(it) { v *= 3 }
        v
    } }

    return columnDP(limit, states, columns) { col, st -> pow2[st] * pow3[col] }
}

/** 互证 DP：转置方向，列 i 递增（i=0..19），状态 = 最后选中的 j（0..12），j 严格递减。 */
private fun countRowDP(limit: Int): ByteArray {
    var states = 0
    var p3 = 1L
    while (p3 < limit) {
        states++
        p3 *= 3
    }
    val pow3 = LongArray(states) { run {
        var v = 1L
        repeat(it) { v *= 3 }
        v
    } }

    var columns = 0
    var p2 = 1L
    while (p2 < limit) {
        columns++
        p2 = p2 shl 1
    }
    val pow2 = LongArray(columns) { 1L shl it }

    return columnDP(limit, states, columns) { col, st -> pow2[col] * pow3[st] }
}

/**
 * 暴力：直接按定义回溯枚举所有反链（任意两项互不整除），不借助「列/行递减」的刻画。
 * 从小到大选 3-光滑数；新项 x ≥ 已选项，故只需检查 x 能否被已选项整除。
 * 结果同样饱和到 2，返回 length-(limit+1) 的字节数组。
 */
private fun bruteForceCounts(limit: Int): ByteArray {
    val tmp = ArrayList<Int>()
    var p3 = 1L
    while (p3 <= limit) {
        var v = p3
        while (v <= limit) {
            tmp.add(v.toInt())
            v *= 2
        }
        p3 *= 3
    }
    tmp.sort()
    val terms = tmp.toIntArray()
    val chosen = IntArray(terms.size)
    val counts = ByteArray(limit + 1)

    fun dfs(start: Int, depth: Int, sum: Int) {
        if (depth > 0 && counts[sum] < 2) counts[sum]++
        for (k in start until terms.size) {
            val x = terms[k]
            if (sum + x > limit) break
            var ok = true
            for (q in 0 until depth) {
                if (x % chosen[q] == 0) {
                    ok = false
                    break
                }
            }
            if (!ok) continue
            chosen[depth] = x
            dfs(k + 1, depth + 1, sum + x)
        }
    }
    dfs(0, 0, 0)
    counts[0] = 0
    return counts
}

/** 对 limit 以内（不含 limit）且 P(q)=1 的素数求和。 */
private fun sumUniquePrimes(p: ByteArray, limit: Int): Long {
    val composite = BooleanArray(limit)
    var i = 2
    while (i.toLong() * i < limit) {
        if (!composite[i]) {
            var m = i * i
            while (m < limit) {
                composite[m] = true
                m += i
            }
        }
        i++
    }
    var sum = 0L
    for (q in 2 until limit) {
        if (!composite[q] && p[q].toInt() == 1) sum += q
    }
    return sum
}

private inline fun <T> timedBest(runs: Int, body: () -> T): Pair<T, Double> {
    var result = body() // JIT 预热
    var best = Double.MAX_VALUE
    for (k in 0 until runs) {
        val st = System.nanoTime()
        result = body()
        val ms = (System.nanoTime() - st) / 1e6
        if (ms < best) best = ms
    }
    return result to best
}

fun main() {
    println("== 题面自检 ==")
    val n = LIMIT

    val (mainRun, optMs) = timedBest(3) {
        val p = countColumnDP(n)
        p to sumUniquePrimes(p, n)
    }
    val p = mainRun.first
    val answer = mainRun.second
    println("  P(11) = " + p[11] + "  " + (if (p[11].toInt() == 2) "-> 与题面一致" else "-> 不一致！"))
    println("  P(17) = " + p[17] + "  " + (if (p[17].toInt() == 1) "-> 与题面一致" else "-> 不一致！"))
    val sum100 = sumUniquePrimes(p, 100)
    println("  sum_{q<100, P(q)=1} q = " + sum100 + "  " + (if (sum100 == 233L) "-> 与题面一致" else "-> 不一致！"))

    println("== 暴力回溯 vs 主 DP（n < " + BRUTE_LIMIT + "） ==")
    val (brute, bruteMs) = timedBest(3) { bruteForceCounts(BRUTE_LIMIT) }
    var bruteOk = true
    var bad = -1
    for (s in 1..BRUTE_LIMIT) {
        if (brute[s] != p[s]) {
            bruteOk = false
            bad = s
            break
        }
    }
    println("  逐项一致: " + bruteOk + (if (bad >= 0) "（首个不一致 n=$bad）" else ""))
    val brutePrimeSum = run {
        val comp = BooleanArray(BRUTE_LIMIT)
        var cand = 2
        while (cand.toLong() * cand < BRUTE_LIMIT) {
            if (!comp[cand]) {
                var m = cand * cand
                while (m < BRUTE_LIMIT) { comp[m] = true; m += cand }
            }
            cand++
        }
        var s = 0L
        for (q in 2 until BRUTE_LIMIT) if (!comp[q] && brute[q].toInt() == 1) s += q
        s
    }
    println("  暴力版 sum_{q<" + BRUTE_LIMIT + ", P(q)=1} q = " + brutePrimeSum)

    println("== 转置方向 DP 全表互证（n < " + LIMIT + "） ==")
    val (rowP, rowMs) = timedBest(3) { countRowDP(n) }
    var rowOk = true
    for (s in 1 until n) {
        if (rowP[s] != p[s]) {
            rowOk = false
            bad = s
            break
        }
    }
    val rowAnswer = sumUniquePrimes(rowP, n)
    println("  整张表逐项一致: " + rowOk + (if (bad >= 0) "（首个不一致 n=$bad）" else ""))
    println("  转置 DP 答案 = " + rowAnswer + "  " + (if (rowAnswer == answer) "-> 与主 DP 一致" else "-> 不一致！"))

    println("== 正式求解 ==")
    println("答案 = " + answer)
    println("OPT_MS: " + String.format("%.3f", optMs) + "  （列方向 DP + 筛法求和，n<10^6）")
    println("ROW_MS: " + String.format("%.3f", rowMs) + "  （转置方向 DP，全表互证）")
    println("BRUTE_MS: " + String.format("%.3f", bruteMs) + "  （回溯枚举反链，n<" + BRUTE_LIMIT + "）")
}

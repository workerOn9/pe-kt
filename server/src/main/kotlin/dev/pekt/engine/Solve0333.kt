package dev.pekt.engine

import dev.pekt.math.sieve

/**
 * PE 333 — Special Partitions（特殊拆分）
 *
 * 题目：把 n 拆成若干 2^i·3^j（i,j≥0）之和，任意两项互不整除；P(n) 为合法拆分个数。
 *      求所有满足 P(q)=1 的素数 q<10^6 之和。
 *
 * 推导（详见 content/problems/0333/solution.kt 头部与 0333/analysis.md）：
 *
 *   1. 2^a·3^b | 2^c·3^d ⟺ a≤c 且 b≤d，故合法拆分就是网格 N² 中的反链；
 *      按 j 升序排列后 i 必须严格递减，所以每列 j 至多选一个 i，且 j 递增时 i 严格递减。
 *   2. 按列 j 递增 DP：状态 = (最后选中的 i, 当前和 s)，哨兵 i=20 表示尚未选过。
 *      转移：跳过，或选 i'<last_i（和增加 2^i'·3^j）。
 *      把「last_i>i' 的状态」预存成后缀和 running，即得 O(#j·#i·N) 的递推：
 *        dp_j[i][s] = dp_{j−1}[i][s] + Σ_{i'>i} dp_{j−1}[i'][s−v_{i,j}]。
 *   3. 只判 P(n) 是否等于 1，所有计数饱和到 2，ByteArray 存；后缀和可逐行维护。
 *      原地更新时 i 从大到小、s 从大到小，即可先读到旧值再覆盖。
 *   4. 对 q<10^6 的素数筛出 P(q)=1 者求和。
 *
 * 自证（solution.kt 内）：P(11)=2、P(17)=1；100 以内此类素数之和 233；
 * 暴力回溯在 n<10^5 上与主 DP 逐项一致；转置方向 DP 在 n<10^6 整张表上逐项一致。
 *
 * 最终答案：3053105。本机实测（JIT 预热后 3 轮最快）：约 229 ms。
 */
internal fun solve0333Impl(): Long {
    val limit = 1_000_000
    val p = countColumnDP333(limit)
    val isPrime = sieve(limit)
    var sum = 0L
    for (q in 2 until limit) {
        if (isPrime[q] && p[q].toInt() == 1) sum += q
    }
    return sum
}

/**
 * 通用「列方向 + 后缀和 + 计数饱和到 2」的 DP（与 solution.kt 的 columnDP 相同逻辑）。
 *
 * @param limit   只统计和 s ∈ [0, limit)
 * @param states  状态 0..states−1：上一列选中的指数；states 为哨兵（尚未选过）
 * @param columns 依次处理的列数（同一列至多选一项）
 * @param value   (col, state) → 该项的值；≥ limit 表示该项不可选
 * @return length-limit 的字节数组，r[s] = min(2, 合法拆分个数)（s≥1）；r[0]=0
 */
private inline fun columnDP333(
    limit: Int,
    states: Int,
    columns: Int,
    value: (col: Int, state: Int) -> Long,
): ByteArray {
    val dp = ByteArray((states + 1) * limit)
    dp[states * limit] = 1 // 哨兵：空选取的和为 0
    val running = ByteArray(limit)

    for (col in 0 until columns) {
        java.util.Arrays.fill(running, 0)
        running[0] = 1 // 进入 state=states−1 时，running = 哨兵
        for (st in states - 1 downTo 0) {
            val v = value(col, st)
            val base = st * limit
            if (v < limit) {
                val vv = v.toInt()
                var t = limit - 1
                while (t >= vv) {
                    val old = dp[base + t].toInt()
                    var x = old + running[t - vv]
                    if (x > 2) x = 2
                    dp[base + t] = x.toByte()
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
                // 该项超过上限不可选，但旧状态仍要并入后缀和。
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

    // n≥1 时答案 = Σ_{st<states} dp[st][n]；哨兵只在 n=0 有值。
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

/** 主 DP：列 j=0..12 递增，状态 = 最后选中的 i=0..19，i 严格递减。 */
private fun countColumnDP333(limit: Int): ByteArray {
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

    return columnDP333(limit, states, columns) { col, st -> pow2[st] * pow3[col] }
}

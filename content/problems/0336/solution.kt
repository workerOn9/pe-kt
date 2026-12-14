#!/usr/bin/env kotlin
/**
 * Project Euler 336 — Maximix Arrangements（最费转盘）
 *
 * 题目：n 节车厢排成一个排列；一次「转盘」= 把某个后缀翻转 180°。Simple Simon 依次把
 *      A、B、C、… 摆到最前：设当前活跃后缀长 m、下一目标字母在其中的下标为 i（0 基），
 *      则 i=0 不用转；i=m−1 翻转整段后缀 1 次；1≤i≤m−2 时先翻转从 i 起的后缀把目标甩到
 *      末尾，再翻转整段，共 2 次。Simon 的总次数取遍所有排列的最大值，达到最大值的叫
 *      maximix 排列。求 n=11 的第 2011 个字典序 maximix 排列。
 *
 * 思路推导
 * --------
 * 1. 步数上界：m≥3 每步至多 2 次，m=2 至多 1 次，m=1 为 0，故总数 ≤ 2(n−2)+1 = 2n−3。
 *    maximix ⟺ 每一步都取到上界：m≥3 时目标字母位于后缀内部（相对下标 1..m−2），
 *    m=2 时目标位于末尾（下标 1）。n=4 时 2n−3=5，n=6 时 9，n=11 时 19。
 * 2. 选择序列：设 m 长当前后缀为 S，目标字母 T 位于相对下标 i∈[1,m−2]。两次翻转后
 *      S → S[i..m−1] + reverse(S[0..i−1])，T 落在最前并被固定；新的活跃后缀（长 m−1）为
 *      N = S[i+1..m−1] + reverse(S[0..i−1]).
 *    记 A = S[i+1..m−1]（长 m−1−i）、B = reverse(S[0..i−1])（长 i），则 N = A+B，反解得
 *      S = reverse(B) + T + A.
 *    于是选择序列 (i_n, i_{n−1}, …, i_3)（i_m∈[1,m−2]）与 maximix 排列一一对应：
 *    给定排列可正向模拟读出选择序列；从最后 1 个字母（第 n 个目标，'A'+n−1）出发反向
 *    逐层还原可由选择序列唯一得到排列。方案数 ∏_{m=3}^{n}(m−2) = (n−2)!。
 *    m=2 的边界固定 i=1：S = reverse(B)+T，B 是此时剩下的那个字母，即 S = 该字母 + T。
 * 3. n=11：9! = 362880 个选择序列（i_11∈1..9，…，i_3∈1..1），反向还原出 362880 个排列，
 *    按字典序排序后取第 2011 个（0 基下标 2010）。
 *
 * 验证
 * --------
 * 1. 题面样例：n=4 全枚举 4!=24 个排列，max=5，maximix 恰为 [DACB, DBAC]；
 *    n=6 全枚举 6!=720 个排列，max=9，maximix 恰 24 个，第 10 个为 DFAECB。
 * 2. 双方法互证：n=4..9 上「全枚举 n! 排列 + 按题面定义模拟 Simon」得到的 maximix 集合，
 *    与「选择序列双射反推」得到的集合逐一相同（n=7:120、n=8:720、n=9:5040 = (n−2)!）。
 * 3. n=11：选择序列生成的 362880 个排列互不相同；逐个按定义模拟，Simon 步数都等于 19。
 *    完整枚举 11! = 39916800 个排列的暴力法也给出 max=19、count=362880，且第 2011 个
 *    为同一答案（main 同时跑暴力基准并与之比对）。
 *
 * 复杂度：暴力 O(n!·n²)；选择序列法生成 (n−2)! 个排列（每个 O(n) 还原），排序
 *    O((n−2)!·n log n)，n=11 时约 3.6×10⁵ 个字符串。
 *
 * 本机实跑答案：CAGBIHEFJDK（与完整 11! 暴力枚举一致）。
 *
 * 运行：kotlinc solution.kt -include-runtime -d solution.jar && java -jar solution.jar
 *      （本机无 kotlinc，用 scripts/kotlinc-shim.sh 编译运行）
 */

private const val N_TARGET = 11
private const val K_TARGET = 2011

/** 原地翻转 a[l0..r0]。 */
private fun reverseRange(a: IntArray, l0: Int, r0: Int) {
    var l = l0
    var r = r0
    while (l < r) {
        val t = a[l]; a[l] = a[r]; a[r] = t
        l++; r--
    }
}

/**
 * 按题面定义直接模拟 Simple Simon：依次把 0,1,…,n−2 号目标摆到最前。
 * 返回转盘总次数。
 */
private fun simonMoves(p: IntArray, n: Int): Int {
    var moves = 0
    for (t in 0 until n - 1) {           // 目标字母 t（0=A, 1=B, …），当前活跃后缀为 p[t..n−1]
        val m = n - t
        var idx = t
        while (p[idx] != t) idx++        // 目标在活跃后缀中的绝对下标
        val i = idx - t                  // 相对下标
        if (i == 0) continue             // 已在最前，0 次
        if (i == m - 1) {                // 在末尾：翻转整段，1 次
            reverseRange(p, t, n - 1)
            moves += 1
        } else {                         // 内部：先翻到末尾，再整段翻转，2 次
            reverseRange(p, t + i, n - 1)
            reverseRange(p, t, n - 1)
            moves += 2
        }
    }
    return moves
}

/** 字典序下一个排列（原地）；已是最后一个排列时返回 false。 */
private fun nextPermutation(a: IntArray): Boolean {
    var i = a.size - 2
    while (i >= 0 && a[i] >= a[i + 1]) i--
    if (i < 0) return false
    var j = a.size - 1
    while (a[j] <= a[i]) j--
    val t = a[i]; a[i] = a[j]; a[j] = t
    var l = i + 1
    var r = a.size - 1
    while (l < r) {
        val u = a[l]; a[l] = a[r]; a[r] = u
        l++; r--
    }
    return true
}

private fun letters(p: IntArray): String = String(CharArray(p.size) { ('A' + p[it]) })

/**
 * 暴力：按字典序枚举全部 n! 个排列，逐个按定义模拟 Simon。
 * 返回 (最大转盘次数, maximix 个数, 其中第 kth 个字典序排列)。
 */
private fun bruteMaximix(n: Int, kth: Int): Triple<Int, Int, String> {
    val p = IntArray(n) { it }
    val q = IntArray(n)
    var best = -1
    var count = 0
    var kthStr = ""
    do {
        System.arraycopy(p, 0, q, 0, n)  // 模拟会改动排列，先备份到工作数组
        val c = simonMoves(q, n)
        if (c > best) {
            best = c
            count = 1
            kthStr = if (kth == 1) letters(p) else ""
        } else if (c == best) {
            count++
            if (count == kth) kthStr = letters(p)
        }
    } while (nextPermutation(p))
    return Triple(best, count, kthStr)
}

/** 暴力地列出全部 maximix 排列（nextPermutation 按字典序枚举，故结果天然有序）。 */
private fun bruteMaximixList(n: Int): MutableList<String> {
    val p = IntArray(n) { it }
    val q = IntArray(n)
    val out = ArrayList<String>()
    var best = -1
    do {
        System.arraycopy(p, 0, q, 0, n)
        val c = simonMoves(q, n)
        if (c > best) {
            best = c
            out.clear()
            out.add(letters(p))
        } else if (c == best) {
            out.add(letters(p))
        }
    } while (nextPermutation(p))
    return out
}

/**
 * 选择序列双射：从 m=1 的最后一个目标字母开始，按 m=2,3,…,n 逐层反向还原。
 *
 * 当前 cur[0..m−2] 是长 m−1 的活跃后缀 N；本层目标字母 T = 'A'+(n−m)。
 * 选 i∈[1,m−2]（m=2 时 i=1），令 A = N[0..m−2−i]、B = N[m−1−i..m−2]，
 * 则 N = A+B，旧后缀 S = reverse(B) + T + A。
 *
 * 返回全部 (n−2)! 个排列，已按字典序排序。
 */
private fun generateMaximix(n: Int): ArrayList<String> {
    val out = ArrayList<String>()
    val cur = CharArray(n)
    cur[0] = ('A' + n - 1)               // m=1：只剩最后一个目标字母（n=11 时为 K）
    fun rec(m: Int) {
        if (m == n + 1) {
            out.add(String(cur))
            return
        }
        val t = ('A' + (n - m))          // 本层要固定的目标字母
        if (m == 2) {
            cur[1] = t                   // i=1：S = reverse(B)+T = 原字母 + T
            rec(m + 1)
        } else {
            val saved = cur.copyOfRange(0, m - 1)   // 旧后缀 N（长 m−1）
            val tmp = CharArray(m)
            for (i in 1..m - 2) {                   // 枚举目标在 N 中的内部位置 i
                val aLen = m - 1 - i
                for (j in 0 until i) tmp[j] = saved[m - 2 - j]    // reverse(B)
                tmp[i] = t                                        // T
                for (j in 0 until aLen) tmp[i + 1 + j] = saved[j] // A
                for (j in 0 until m) cur[j] = tmp[j]
                rec(m + 1)
            }
            for (j in 0 until m - 1) cur[j] = saved[j]
        }
    }
    rec(2)
    out.sort()
    return out
}

private fun parseLetters(s: String): IntArray = IntArray(s.length) { s[it] - 'A' }

private fun factorial(n: Int): Int {
    var f = 1
    for (i in 2..n) f *= i
    return f
}

private inline fun <T> bestTime(runs: Int = 3, body: () -> T): Pair<T, Double> {
    var last: T = body()                 // JIT 预热
    var best = Double.MAX_VALUE
    repeat(runs) {
        val st = System.nanoTime()
        last = body()
        val ms = (System.nanoTime() - st) / 1e6
        if (ms < best) best = ms
    }
    return last to best
}

fun main() {
    println("== 题面样例与全枚举互证（n=4..9） ==")
    for (n in 4..9) {
        val gen = generateMaximix(n)
        val brute = bruteMaximixList(n)
        val expectedCount = factorial(n - 2)
        val same = gen == brute
        val ok = same && gen.size == expectedCount && gen.toSet().size == gen.size
        println(
            "n=$n: 选择序列 ${gen.size} 个 / 暴力 ${brute.size} 个，期望 (n−2)! = $expectedCount" +
                (if (ok) " -> 集合一致且互异" else " -> 不一致！")
        )
        if (!ok) error("n=$n 双方法互证失败")
        if (n == 4) println("  n=4 maximix: " + gen.joinToString(", ") + "（max=" + (2 * n - 3) + "）")
        if (n == 6) println("  n=6 第 10 个 = " + gen[9] + "（期望 DFAECB）")
    }
    check(generateMaximix(4)[0] == "DACB" && generateMaximix(4)[1] == "DBAC")
    check(generateMaximix(6)[9] == "DFAECB")

    // 各 n 的最大步数由暴力实测：5,9,11,13,15
    for (n in 4..9) {
        val r = bruteMaximix(n, 1)
        check(r.first == 2 * n - 3) { "n=$n 最大步数 ${r.first} != ${2 * n - 3}" }
    }
    val n10 = bruteMaximix(10, 1)        // 顺带给 n=11 的暴力计时做 JIT 预热
    println("n=10 暴力: max=${n10.first}（=2n−3）, count=${n10.second}（=8!）")

    println("== n=11 正式求解 ==")
    val list = generateMaximix(N_TARGET)
    check(list.size == factorial(N_TARGET - 2)) { "数量不是 (n−2)!" }
    check(list.toSet().size == list.size) { "存在重复排列" }
    var allMax = true
    for (s in list) {
        if (simonMoves(parseLetters(s), N_TARGET) != 2 * N_TARGET - 3) { allMax = false; break }
    }
    println("候选数 = ${list.size} = 9!，互不相同；逐个模拟 Simon 步数均为 ${2 * N_TARGET - 3}: $allMax")
    check(allMax)
    val optAnswer = list[K_TARGET - 1]
    println("第 $K_TARGET 个字典序 maximix 排列 = $optAnswer")
    println("前 5 个: " + list.take(5).joinToString(", "))

    println("== 独立暴力对照（枚举 11! = ${factorial(11)} 个排列） ==")
    val stB = System.nanoTime()
    val brute11 = bruteMaximix(N_TARGET, K_TARGET)
    val bruteMs = (System.nanoTime() - stB) / 1e6
    println("暴力: max=${brute11.first}, count=${brute11.second}, 第 $K_TARGET 个 = ${brute11.third}, 耗时 ${"%.1f".format(bruteMs)} ms")
    check(brute11.first == 2 * N_TARGET - 3)
    check(brute11.second == factorial(N_TARGET - 2))
    check(brute11.third == optAnswer) { "暴力与正式求解不一致！" }

    println("== 计时（JIT 预热后） ==")
    val (_, optMs) = bestTime(runs = 3) { generateMaximix(N_TARGET) }
    println("OPT_MS: " + String.format("%.1f", optMs) + "  （选择序列双射：生成 9! 个排列并排序）")
    println("BRUTE_MS: " + String.format("%.1f", bruteMs) + "  （枚举 11! 个排列，逐个模拟 Simon）")
    println("RESULT: $optAnswer")
}

package dev.pekt.engine

/**
 * PE 336 — Maximix Arrangements（最费转盘）
 *
 * 题目：n 节车厢排成一个排列，一次「转盘」= 翻转某个后缀。Simple Simon 依次把 A、B、… 摆到
 *      最前：目标在当前长 m 后缀中的下标为 i 时，i=0 花 0 次，i=m−1 花 1 次，其余花 2 次。
 *      求 n=11 的第 2011 个字典序 maximix 排列（使 Simon 总转盘次数最大的排列）。
 *
 * 推导（详见 content/problems/0336/solution.kt 头部与 0336/analysis.md）：
 *
 *   1. m≥3 每步至多 2 次，m=2 至多 1 次，故总次数 ≤ 2(n−2)+1 = 2n−3；达到上界（maximix）
 *      当且仅当 m≥3 时目标位于后缀内部（相对下标 1..m−2），m=2 时目标位于末尾（下标 1）。
 *   2. 设 m 长当前后缀 S 中目标位于 i：两次翻转后新的活跃后缀为
 *        N = S[i+1..m−1] + reverse(S[0..i−1]) = A+B，
 *      反解得旧后缀 S = reverse(B) + T + A（A=S[i+1..]、B=reverse(S[0..i−1])）。
 *      于是内部下标选择序列 (i_n,…,i_3)（i_m∈[1,m−2]）与 maximix 排列一一对应，共 (n−2)! 个。
 *   3. 从 m=1 的最后一个字母出发，按 m=2..11 逐层反推生成全部 9! = 362880 个排列，按字典序
 *      排序后取下标 2010（0 基）。
 *
 * 自证：n=4 得 {DACB, DBAC}（5 次）；n=6 共 24 个且第 10 个为 DFAECB；n=4..9 的全枚举暴力
 *      与双射集合逐一相同；n=11 的 362880 个候选逐个模拟均为 19 次，完整 11! 暴力枚举给出
 *      同一答案。本机实测（JIT 预热后 3 轮最快）：约 90 ms。
 *
 * 最终答案：CAGBIHEFJDK。
 */
internal fun solve0336Impl(): String {
    val n = 11
    val kth = 2011

    val out = ArrayList<String>()
    val cur = CharArray(n)
    cur[0] = ('A' + n - 1)              // m=1：只剩最后一个目标字母（n=11 时为 K）

    fun rec(m: Int) {
        if (m == n + 1) {
            out.add(String(cur))
            return
        }
        val t = ('A' + (n - m))         // 本层要固定的目标字母
        if (m == 2) {
            cur[1] = t                  // i=1：S = reverse(B)+T = 原字母 + T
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
    return out[kth - 1]
}

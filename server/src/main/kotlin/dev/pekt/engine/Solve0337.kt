package dev.pekt.engine

/**
 * PE 337 — Totient Stairstep Sequences（欧拉函数阶梯数列）
 *
 * 题目：a1=6，对一切 i 有 φ(a_i) < φ(a_{i+1}) < a_i < a_{i+1}；S(N) 为末项 ≤ N 的
 *      序列个数。已知 S(10)=4、S(100)=482073668、S(10000) mod 10^8=73808307。
 *      求 S(20,000,000) mod 10^8。
 *
 * 推导（详见 content/problems/0337/analysis.md 与 0337/solution.kt）：
 *
 *   1. 记 f(y) 为末项恰为 y 的序列数（f(6)=1），则 S(N)=Σ_{y=6}^{N} f(y)，且
 *        f(y) = Σ_{6≤a<y, φ(a)<φ(y)<a} f(a).
 *   2. 对 a≤φ(y)（a≥6）恒有 φ(a)≤a−1<φ(y)，故 φ(a)<φ(y) 自动成立，于是
 *        f(y) = A_y(φ(y)) − S(φ(y)),
 *      其中 A_y(t)=Σ_{6≤a<y, φ(a)<t} f(a)。
 *   3. 随 y 递增在线处理：以 φ 值为下标建 Fenwick 树，把 f(a) 加在位置 φ(a)；
 *      查询到 φ(y)−1 即得 A_y(φ(y))；而 S(φ(y)) 因 φ(y)<y 早已算出。
 *      处理完 y 后把 φ[y] 原位改写成 S(y)，省去单独的前缀和数组。
 *   4. 用线性（欧拉）筛 O(N) 批量求 φ；所有加/查询结果保持 mod 10^8。
 *
 * 自证：精确 O(N²) 暴力给出 S(10)=4、S(100)=482073668；N=10000 时快速法与
 *      暴力均为 73808307；N=20,000,000 时前缀和 Fenwick 与「区间加 Fenwick」
 *      另一套实现均得 85068035（见 solution.kt）。
 *
 * 最终答案：85068035。本机实测（JIT 预热后）：约 1.5–1.9 s；数组约 160 MB。
 */
internal fun solve0337Impl(): Long {
    val n = 20_000_000
    val mod = 100_000_000
    val phi = totients337(n)
    // 下面把 phi[i] 原位改存前缀和 S(i)；S(i)=0 (i<6)。
    for (i in 0..5) phi[i] = 0
    val bit = IntArray(n + 2)
    var prefix = 0
    for (y in 6..n) {
        val t = phi[y]
        val f: Int
        if (y == 6) {
            f = 1
        } else {
            // A_y(t) = Σ_{processed a, φ(a) < t} f(a)
            var idx = t - 1
            var a = 0
            while (idx > 0) {
                a += bit[idx]
                if (a >= mod) a -= mod
                idx -= idx and -idx
            }
            val pref = phi[t] // S(t)，t<y 已在前面的循环写入
            var v = a - pref
            if (v < 0) v += mod
            f = v
        }
        prefix += f
        if (prefix >= mod) prefix -= mod
        phi[y] = prefix // S(y)
        // 把 f 插入 Fenwick（位置 φ(y)）
        var idx = t
        while (idx <= n) {
            var nv = bit[idx] + f
            if (nv >= mod) nv -= mod
            bit[idx] = nv
            idx += idx and -idx
        }
    }
    return prefix.toLong()
}

/** 线性筛：返回所有 φ(0..n)（φ(1)=1）。 */
private fun totients337(n: Int): IntArray {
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

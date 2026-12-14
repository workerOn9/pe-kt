package dev.pekt.engine

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * PE 339 — Peredur Fab Efrawg（佩雷杜尔之子）
 *
 * 状态 (m,b)：m 只羊、b 只黑，Peredur 可把总数缩到 m' ∈ [b,m] 后等下一次叫声。
 * Bellman：V(m,b)=max_{b≤m'≤m}[(b/m')V(m',b+1)+((m'−b)/m')V(m',b−1)]，V(m,0)=0、V(m,m)=m。
 * 最优结构：b≤m/2 时 V(m,b)=A[b]=V(2b−1,b) 与 m 无关；b>m/2 时不移最优，差商
 * D_j = D_1·C(m−1,j−1) 给出闭式递推（p_1=1，p_b=p_{b−1}(2b−3)/(2b−2)）：
 *     r_b = 2p_b/(1+p_b),  A[1]=1,  A[b]=A[b−1]+(2b−1−A[b−1])·r_b,
 *     E(n) = ½·[ A[n] + (2n−A[n])·((2n−1)/n)·p_n + A[n−1] ].
 * 60 位 BigDecimal 计算（Double 对照误差 3.6e−12，六位小数舍入稳定）。
 * 最终答案：19823.542204。
 */
internal fun solve0339Impl(): String {
    val n = 10_000
    val mc = MathContext(60, RoundingMode.HALF_EVEN)
    val two = BigDecimal(2)
    var p = BigDecimal.ONE          // p_1
    var aPrev = BigDecimal.ZERO     // A[0]
    var a = BigDecimal.ONE          // A[1]
    for (b in 2..n) {
        p = p.multiply(BigDecimal(2 * b - 3)).divide(BigDecimal(2 * b - 2), mc)
        val r = two.multiply(p).divide(BigDecimal.ONE.add(p), mc)
        val next = a.add(BigDecimal(2 * b - 1).subtract(a).multiply(r, mc), mc)
        aPrev = a
        a = next
    }
    val vUp = a.add(
        BigDecimal(2 * n).subtract(a)
            .multiply(BigDecimal(2 * n - 1))
            .multiply(p)
            .divide(BigDecimal(n), mc),
        mc,
    )
    val e = vUp.add(aPrev).divide(two, mc)
    return e.setScale(6, RoundingMode.HALF_UP).toPlainString()
}

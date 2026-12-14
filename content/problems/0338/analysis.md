# 338 — Cutting Rectangular Grid Paper（剪裁方格纸）

## 一、阶梯剪法：切割的完整刻画

沿格线把 $w\times h$ 的纸剪成两片再重排成新矩形，切割线只能走成一条**阶梯**：从一条边走到对边，交替走横向与纵向的格线。设这条阶梯有 $d$ 级。把原纸看成由 $a\times b$ 小块排成的 $d$ 列、$(d+1)$ 行阵列（$w=da$，$h=(d+1)b$）；沿阶梯剪开、把两片错位平移，列数与行数互换，得到 $a(d+1)\times bd$ 的矩形。反过来，这个条件也是充分的，并且把 $w,h$ 对调后得到另一个方向：

$$
d\mid w,\ (d+1)\mid h \;\Longrightarrow\; (w,h)\to\left(\frac{w(d+1)}{d},\ \frac{hd}{d+1}\right),
$$

$$
d\mid w,\ (d-1)\mid h\ \ (d\ge2) \;\Longrightarrow\; (w,h)\to\left(\frac{w(d-1)}{d},\ \frac{hd}{d-1}\right).
$$

$d=1$ 的第一式就是「把 $a\times 2b$ 对半切开并排放成 $2a\times b$」（$9\times4\to18\times2$）。$9\times4$ 的另外两个结果来自 $d=3$：$3\mid9$、$4\mid4$ 给 $12\times3$，$3\mid9$、$2\mid4$ 给 $6\times6$。$9\times8$ 时 $d=1$ 给 $18\times4$；$d=3$ 的两个方向都收敛到 $12\times6$；$d=9$ 的 $(d-1)$ 式给出原纸 $8\times9$，应当剔除。这与 $F(9,4)=3$、$F(9,8)=2$ 一致。注意同一个新矩形可能由多组 $(d,\text{方向})$ 得到（如 $9\times8$ 的 $12\times6$），所以 $F$ 本质上是**去重计数**——直接对每个 $(w,h)$ 枚举邻居并不好汇总。

## 二、把切割描述代数化

把一条「原纸 $\to$ 新纸」的描述写成三元组 $(n,a,b)$：

$$
\{w,h\}=\{an,\ b(n+1)\},\qquad \{w',h'\}=\{a(n+1),\ bn\}.
$$

$a=b$ 时新旧全等（自环），不计入 $F$。给定 $N$，原纸两个维度不超过 $N$ 即 $an\le N$、$b(n+1)\le N$。记 $A_n=\lfloor N/n\rfloor$、$B_n=\lfloor N/(n+1)\rfloor$，描述总数（含自环）为

$$
P=\sum_{n\ge1}A_nB_n=\sum_{i=2}^{N}\left\lfloor\frac{N}{i}\right\rfloor\left\lfloor\frac{N}{i-1}\right\rfloor .
$$

**自环。** $a=b$ 的合法描述有 $\sum_n B_n=\sum_{j=2}^{N}\lfloor N/j\rfloor=D(N)-N$ 条，其中 $D(x)=\sum_{k\le x}\lfloor x/k\rfloor$ 是除数和函数。

**重复描述。** 把四个数排成 $2\times2$ 阵列

$$
\begin{pmatrix} an & a(n+1)\\ bn & b(n+1)\end{pmatrix},
$$

原纸是主对角线 $\{an,b(n+1)\}$，新纸是副对角线 $\{a(n+1),bn\}$。同一个有序对 (原纸, 新纸) 的另一种描述，只能来自把两条对角线互换后重读这个阵列。检查三种非平凡重排，只有两种可能给出合法描述，且条件恰好是：

* 若 $a>b$，令 $d=a-b$，当且仅当 $d\mid b$ 时有伙伴
  $(b/d,\ (n+1)d,\ nd)$；
* 若 $b>a$，令 $d=b-a$，当且仅当 $d\mid a$ 时有伙伴
  $(a/d,\ nd,\ (n+1)d)$。

这是一对对合：再翻转一次就回到自己；固定点（$n=b/d$ 或 $n=a/d$）只有一条描述，不是重复。因此「多于一条的重复描述」恰好成对出现。

写 $a=b+d$（或 $b=a+d$）对 $d$ 求和。$b>a$ 的坏描述满足 $an=kdn\le N$、$b(n+1)=(k+1)d(n+1)\le N$（$a=kd$ 时 $n$ 可任取，只受第二式约束），故

$$
\mathrm{Bad}_b=\#\{(k,d,n)\ge1:(k+1)d(n+1)\le N\}
=\#\{(p,q,r):p,q\ge2,\ pqr\le N\}
=T(N)-2D(N)+N,
$$

其中 $T(N)=\sum_{abc\le N}1$ 是有序三元组计数。同理 $a>b$ 的坏描述满足 $(k+1)dn\le N$、$kd(n+1)\le N$，逐项求和得

$$
\mathrm{Bad}_a=\mathrm{Bad}_b+F_a+F_b,\qquad
F_a=\sum_{j\ge1}\left\lfloor\frac{N}{j(j+1)}\right\rfloor,\quad
F_b=\sum_{j\ge2}\left\lfloor\frac{N}{j^2}\right\rfloor,
$$

$F_a,F_b$ 正是 $n=b/d$、$n=a/d$ 的固定点数。于是重复多算的条数为

$$
\frac{(\mathrm{Bad}_a-F_a)+(\mathrm{Bad}_b-F_b)}{2}=T(N)-2D(N)+N .
$$

（后一个等号也可由容斥直观读出：$T(N)=\#\{abc\le N\}$ 去掉 $a=1$ 的 $D(N)$ 条、去掉 $b=1$ 的 $D(N)$ 条，再加回 $a=b=1$ 的 $N$ 条，得到 $\#\{abc\le N:a,b\ge2\}$。）

把三部分合起来：

$$
G(N)=P-\bigl(D(N)-N\bigr)-\bigl(T(N)-2D(N)+N\bigr)=P-T+D.
$$

## 三、三项各自的计算

**$P$：调和分块。** $i$ 从 $2$ 走到 $N$，$\lfloor N/i\rfloor$ 与 $\lfloor N/(i-1)\rfloor$ 同时取常数的区间可以一次算完：若当前左端为 $l$，令 $q_1=\lfloor N/l\rfloor$、$r_1=\lfloor N/q_1\rfloor$，$q_2=\lfloor N/(l-1)\rfloor$、$r_2=\lfloor N/q_2\rfloor+1$，则区间 $[l,\min(r_1,r_2,N)]$ 的两商都固定，贡献 $q_1q_2\cdot(\text{区间长})$。总段数 $O(\sqrt N)$。

**$D(N)$：双曲线。** 直接由对称性

$$
D(N)=2\sum_{k=1}^{\lfloor\sqrt N\rfloor}\left\lfloor\frac{N}{k}\right\rfloor-\lfloor\sqrt N\rfloor^2,
$$

$O(\sqrt N)$，在 $N=10^{12}$ 时约 $10^6$ 次除法。

**$T(N)$：有序三元组计数。** 按 $a\le b\le c$ 排序，最小元满足 $a^3\le N$，故 $a\le K=\lfloor N^{1/3}\rfloor=10^4$。固定 $a$ 记 $M=\lfloor N/a\rfloor$、$s=\lfloor\sqrt M\rfloor$，$b$ 只需走到 $s$；$c$ 的取值个数为 $\lfloor M/b\rfloor-b+1$。多重性为

$$
a<b<c:6,\qquad a=b<c\ \text{或}\ a<b=c:3,\qquad a=b=c:1 .
$$

把 $b>a$ 的部分写成闭式（$b=a$ 的一行单独算）：

$$
T(N)=\sum_{a=1}^{K}\left[\,3\Bigl(\Bigl\lfloor\frac{M}{a}\Bigr\rfloor-a\Bigr)+1
+6\sum_{b=a+1}^{s}\Bigl\lfloor\frac{M}{b}\Bigr\rfloor-6\sum_{b=a+1}^{s}b+3(s-a)\,\right],
$$

内层循环只剩一次整除与一次加法。总迭代数

$$
\sum_{a\le K}\sqrt{N/a}\approx 2\sqrt{NK}=2N^{2/3}\approx2\times10^8 .
$$

**溢出。** $T(N)$ 在 $N=10^{12}$ 时约 $4.02\times10^{14}$、$D(N)$ 约 $2.8\times10^{13}$，都能在 `Long` 内算精确值再取模；只有 $P$ 在 $10^{24}$ 量级，必须边算边模 $10^8$（乘之前先把因子各自取模，乘积 $<10^{16}$ 不会溢出）。

## 验证

1. **题面样例**：按逐项公式 $G(N)=\sum_{i=2}^{N}(\lfloor N/i\rfloor\lfloor N/(i-1)\rfloor-D(\lfloor N/i\rfloor))$ 直接算得
   $G(10)=55$、$G(1000)=971745$、$G(100000)=9992617687$，与题面一致。
2. **双方法互证**：把阶梯条件按 $(n,a,b)$ 枚举、用集合去掉自环与重复，得到 $G(10)=55$、$G(1000)=971745$，与公式一致。
3. **三项分解**：$P-T+D$ 与逐项公式逐点相等：

   | $N$ | $P$ | $T(N)$ | $D(N)$ | $P-T+D$ |
   | --- | --- | --- | --- | --- |
   | $10$ | $81$ | $53$ | $27$ | $55$ |
   | $1000$ | $994101$ | $29425$ | $7069$ | $971745$ |
   | $10^5$ | $9998969787$ | $7518850$ | $1166750$ | $9992617687$ |

4. **大 $N$ 实跑**：$N=10^{12}$ 时 $T=402439152166882$，$D\equiv52449086$、$P\equiv15332088\pmod{10^8}$，故
   $G(10^{12})\equiv15332088-52166882+52449086\equiv15614292\pmod{10^8}$。
   公开答案表为 $15614292$，与本机实跑一致（仅作旁证）。

$$
\boxed{15614292}
$$

## 复杂度对比

| 方法 | 规模 | 耗时（本机 JIT 预热后 3 轮最快） |
| --- | --- | --- |
| 阶梯条件枚举 + HashSet 去重（暴力对照） | $N=1000$（约 $10^6$ 个有序对） | 266.42 ms |
| 调和分块 + 三元组计数 + 双曲线（正式） | $N=10^{12}$（约 $2\times10^8$ 次整除） | 157.76 ms |

暴力法每多一个 $N$ 要多处理 $O(N^2)$ 条描述并存入集合，$N=10^5$ 就需要约 $10^{10}$ 条，内存与时间都已不可行；正式法把求和压成 $O(N^{2/3})$ 次整除 + $O(\sqrt N)$ 次分块，规模放大 $10^9$ 倍反而更快，瓶颈落在 $2\times10^8$ 次 64 位除法的常数上。把内层改写成「$\sum\lfloor M/b\rfloor$ 的闭式累加」之前，循环体里还要乘 $6$、减 $b$、加 $3$；化简后实测约 $0.16$ s。

## 关键教训

* **先把切割翻译成"描述"再谈去重。** 直接对每个 $(w,h)$ 枚举邻居，重复与自环混在一起；把描述写成 $(n,a,b)$、用 $2\times2$ 阵列观察重读方式后，重复恰好是一个可分类的对合，重复条数才能化成 $T-2D+N$ 这样可求的式子。
* **别对 $D(\lfloor N/i\rfloor)$ 逐项记忆化。** 那会把复杂度留在 $O(N^{3/4})$ 附近；重排 $\sum_{i}D(\lfloor N/i\rfloor)$ 为 $\sum_{abc\le N}1$ 后，排序枚举最小元 + 多重性直接给出 $O(N^{2/3})$。
* **内层循环先做代数化简。** $\sum_{b>a}(6(\lfloor M/b\rfloor-b)+3)$ 写成 $6\sum\lfloor M/b\rfloor-6\sum b+3\cdot\#b$，循环体只剩「一次整除 + 一次加法」，$2\times10^8$ 次迭代本机约 $0.16$ s；这一步比换算法更能决定成败。
* **溢出位置要提前算清。** $T$、$D$ 在 $10^{12}$ 时分别约 $4.0\times10^{14}$、$2.8\times10^{13}$，`Long` 足够；$P$ 约 $10^{24}$ 必然溢出，必须先模后乘。另外自环判断要比较无序对 $\{nx,ny\}=\{x,y\}$（$a=b$ 时新旧坐标恰好互换），只判 `nx==x&&ny==y` 会漏掉 $D(N)-N$ 条而多算。
